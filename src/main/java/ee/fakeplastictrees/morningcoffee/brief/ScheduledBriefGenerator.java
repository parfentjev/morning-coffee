package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.Config;
import ee.fakeplastictrees.morningcoffee.common.RepositoryException;
import ee.fakeplastictrees.morningcoffee.feed.FeedService;
import java.io.Closeable;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class ScheduledBriefGenerator implements Closeable {
  private static final Logger logger = LogManager.getLogger();
  private static final int RETRY_LIMIT = 3;
  private static final int MIN_ENTRIES = 5;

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
            logger.debug("generating a new brief");

            // TODO: propagate cursor read failures so the scheduler retries
            var lastEntryId =
                briefService.latest(1).stream()
                    .findFirst()
                    .map(BriefDto::lastEntryfId)
                    .or(
                        () -> {
                          try {
                            // TODO: explain why 21; don't forget why before that
                            return Optional.of(feedService.getEntries(21).getLast().id());
                          } catch (NoSuchElementException e) {
                            // TODO: idk,  do something
                            return Optional.empty();
                          } catch (RepositoryException e) {
                            // TODO: propagate
                            return Optional.empty();
                          }
                        });

            if (lastEntryId.isPresent()) {
              var feedEntries = feedService.getEntriesWithContentAfterId(lastEntryId.get());
              if (feedEntries.size() >= MIN_ENTRIES) {
                // TODO: update the prompt, the current assumes the model should be aware of the
                // current date
                // TODO: entry can potentially contain breaking symbols, escape?
                var formattedFeedEntries =
                    feedEntries.stream()
                        .map(
                            entry ->
                                """
                                <entry feedName="%s" title="%s" link="%s" publishedAt="%s" body="%s" />
                                """
                                    .formatted(
                                        entry.feedName(),
                                        entry.title(),
                                        entry.link(),
                                        entry.publishedAt(),
                                        entry.body()))
                        .collect(Collectors.joining());
                briefService.generate(formattedFeedEntries, feedEntries.getFirst().id());
              }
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

  private Duration timeUntilScheduledHour() {
    var now = ZonedDateTime.now(timeZone);
    var scheduledTime = now.toLocalDate().atTime(scheduledHour, scheduledMinute).atZone(timeZone);
    if (now.isAfter(scheduledTime)) {
      scheduledTime = scheduledTime.plusDays(1);
    }

    return Duration.between(now, scheduledTime);
  }
}
