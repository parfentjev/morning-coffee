package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.Config;
import ee.fakeplastictrees.morningcoffee.feed.FeedEntryWithContentDto;
import ee.fakeplastictrees.morningcoffee.feed.FeedService;
import java.io.Closeable;
import java.io.StringWriter;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.OptionalInt;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/// Schedules daily brief generation and retries failed attempts.
public class ScheduledBriefExecutor implements Closeable {
  private static final Logger logger = LogManager.getLogger();

  private static final int RETRY_LIMIT = 3;
  private static final int MIN_ENTRIES = 10;

  private final BriefProvider briefProvider;
  private final BriefGenerator briefGenerator;
  private final FeedService feedService;
  private final ZoneId timeZone;
  private final int scheduledHour;
  private final int scheduledMinute;
  private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(1);

  /// Creates the daily job that resumes from the latest published brief.
  ///
  /// @param config local schedule for generation
  /// @param briefProvider reader for the last published checkpoint
  /// @param briefGenerator generator for the selected feed entries
  /// @param feedService source of pending feed entries
  public ScheduledBriefExecutor(
      Config.Brief.Schedule config,
      BriefProvider briefProvider,
      BriefGenerator briefGenerator,
      FeedService feedService) {
    this.briefProvider = briefProvider;
    this.briefGenerator = briefGenerator;
    this.feedService = feedService;

    this.timeZone = config.timeZone();
    this.scheduledHour = config.hour();
    this.scheduledMinute = config.minute();
  }

  /// Schedules the first run at the configured local time.
  public void start() {
    scheduleNext(0, OptionalInt.empty());
  }

  @Override
  public synchronized void close() {
    executor.shutdownNow();
  }

  /// Schedules the next daily run or a retry after a failed attempt.
  ///
  /// @param retryCount zero for a daily run, or the one-based retry number
  /// @param maxBatchEntries maximum entries to submit, or empty to submit all pending entries
  private synchronized void scheduleNext(int retryCount, OptionalInt maxBatchEntries) {
    if (executor.isShutdown()) {
      return;
    }

    var timeUntil = timeUntilScheduledHour();
    if (retryCount > 0) {
      if (retryCount <= RETRY_LIMIT) {
        timeUntil = Duration.ofMinutes(1);
      } else {
        logger.info("reached RETRY_LIMIT");
        scheduleNext(0, OptionalInt.empty());
        return;
      }
    }

    logger.info("scheduling the next brief to be generated in {}", timeUntil);
    executor.schedule(
        () -> {
          try {
            var checkpoint =
                briefProvider.latest(1).stream().findFirst().map(BriefDto::lastEntryfId);
            var entries = feedService.getBriefEntries(checkpoint);
            if (entries.size() >= MIN_ENTRIES) {
              var count = Math.min(entries.size(), maxBatchEntries.orElse(entries.size()));
              var nextBatchSize = generateBatch(entries.subList(0, count));
              if (nextBatchSize.isPresent()) {
                scheduleNext(retryCount + 1, nextBatchSize);

                return;
              }
            } else {
              logger.info(
                  "skipping brief generation with {} of {} required entries",
                  entries.size(),
                  MIN_ENTRIES);
            }

            scheduleNext(0, OptionalInt.empty());
          } catch (Throwable cause) {
            logger.error("brief generator exception", cause);
            scheduleNext(retryCount + 1, maxBatchEntries);
          }
        },
        timeUntil.toNanos(),
        TimeUnit.NANOSECONDS);
  }

  /// Requests a brief for the supplied entries, using the last entry as its checkpoint.
  ///
  /// @param entries nonempty batch in ascending entry ID order
  /// @return a smaller batch size after a provider size failure, or empty when generation succeeds
  ///   or a single entry already reaches the provider limit
  /// @throws BriefGenerationException if generation or persistence fails for another reason
  private OptionalInt generateBatch(List<FeedEntryWithContentDto> entries)
      throws BriefGenerationException {
    var xml =
        entries.stream()
            .map(ScheduledBriefExecutor::formatEntry)
            .collect(Collectors.joining("\n", "<feedEntries>\n", "\n</feedEntries>"));

    try {
      briefGenerator.generate(xml, entries.getLast().id());
      logger.info("completed generation request for {} feed entries", entries.size());
    } catch (BriefSizeException e) {
      logger.warn("brief size limit reached with {} entries", entries.size(), e);
      if (entries.size() > 1) {
        return OptionalInt.of(Math.max(1, entries.size() / 3));
      }
    }

    return OptionalInt.empty();
  }

  private static String formatEntry(FeedEntryWithContentDto entry) {
    var output = new StringWriter();
    try {
      var writer = XMLOutputFactory.newDefaultFactory().createXMLStreamWriter(output);
      writer.writeStartElement("entity");
      writeElement(writer, "feedName", entry.feedName());
      writeElement(writer, "title", entry.title());
      writeElement(writer, "link", entry.link());
      writeElement(writer, "publishedAt", entry.publishedAt().toString());
      writeElement(writer, "body", entry.body());
      writer.writeEndElement();
      writer.close();

      return output.toString();
    } catch (XMLStreamException e) {
      throw new IllegalStateException("failed to format feed entry " + entry.id(), e);
    }
  }

  private static void writeElement(XMLStreamWriter writer, String name, String value)
      throws XMLStreamException {
    writer.writeStartElement(name);

    if (value != null) {
      writer.writeCharacters(value);
    }

    writer.writeEndElement();
  }

  private Duration timeUntilScheduledHour() {
    var now = ZonedDateTime.now(timeZone);
    var scheduledTime = now.toLocalDate().atTime(scheduledHour, scheduledMinute).atZone(timeZone);
    if (now.isAfter(scheduledTime)) {
      scheduledTime = scheduledTime.plusDays(1);
    }

    return Duration.between(now, scheduledTime);
  }
}
