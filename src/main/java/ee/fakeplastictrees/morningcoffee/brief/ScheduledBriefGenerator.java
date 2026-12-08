package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.Config;
import ee.fakeplastictrees.morningcoffee.feed.FeedEntryWithContentDto;
import ee.fakeplastictrees.morningcoffee.feed.FeedService;
import java.io.Closeable;
import java.io.StringWriter;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ScheduledBriefGenerator implements Closeable {
  private static final Logger logger = LogManager.getLogger();

  private static final int RETRY_LIMIT = 3;
  private static final int MIN_ENTRIES = 5;
  private static final int FIRST_BRIEF_ENTRIES = 20;

  private final BriefService briefService;
  private final FeedService feedService;
  private final ZoneId timeZone;
  private final int scheduledHour;
  private final int scheduledMinute;
  private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(1);

  public ScheduledBriefGenerator(
      Config.Brief.Schedule config, BriefService briefService, FeedService feedService) {
    this.briefService = briefService;
    this.feedService = feedService;

    this.timeZone = config.timeZone();
    this.scheduledHour = config.hour();
    this.scheduledMinute = config.minute();
  }

  public void start() {
    scheduleNext(0);
  }

  @Override
  public synchronized void close() {
    executor.shutdownNow();
  }

  private synchronized void scheduleNext(final int retryCount) {
    if (executor.isShutdown()) {
      return;
    }

    var timeUntil = timeUntilScheduledHour();
    if (retryCount > 0) {
      if (retryCount <= RETRY_LIMIT) {
        timeUntil = Duration.ofMinutes(1);
      } else {
        logger.info("reached RETRY_LIMIT");
        scheduleNext(0);
        return;
      }
    }

    logger.info("scheduling the next brief to be generated in {}", timeUntil);
    executor.schedule(
        () -> {
          try {
            var lastEntryId =
                briefService.latest(1).stream()
                    .findFirst()
                    .map(BriefDto::lastEntryfId)
                    .orElseGet(
                        () -> {
                          try {
                            // FIRST_BRIEF_ENTRIES says: "I want n latest entires in the first
                            // brief." So we need to get `n + 1` entires to use that `+ 1` as a
                            // cutoff point for `getEntriesWithContentAfterId` below.
                            return feedService.getEntries(FIRST_BRIEF_ENTRIES + 1).getLast().id();
                          } catch (Exception e) {
                            throw new RuntimeException(e);
                          }
                        });

            var feedEntries = feedService.getEntriesWithContentAfterId(lastEntryId);
            var entryCount = feedEntries.size();
            if (entryCount >= MIN_ENTRIES) {
              logger.info("generating a brief from {} feed entries", entryCount);
              var formattedFeedEntries =
                  feedEntries.stream()
                      .map(ScheduledBriefGenerator::formatEntry)
                      .collect(Collectors.joining("\n", "<feedEntries>\n", "\n</feedEntries>"));
              briefService.generate(formattedFeedEntries, feedEntries.getFirst().id());
              logger.info("generated a brief from {} feed entries", entryCount);
            } else {
              logger.info(
                  "skipping brief generation with {} of {} required entries",
                  entryCount,
                  MIN_ENTRIES);
            }

            scheduleNext(0);
          } catch (Throwable cause) {
            logger.error("brief generator exception", cause);
            scheduleNext(retryCount + 1);
          }
        },
        timeUntil.toNanos(),
        TimeUnit.NANOSECONDS);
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
