package ee.fakeplastictrees.morningcoffee.feed;

import static java.util.Objects.requireNonNull;

import java.time.OffsetDateTime;
import java.util.UUID;

/// Represents a feed entry prepared for display.
///
/// @param feedName feed display name
/// @param title entry title
/// @param link entry URL
/// @param publishedAt entry publication time
public record FeedEntryDto(
    UUID id, String feedName, String title, String link, OffsetDateTime publishedAt) {
  public FeedEntryDto {
    requireNonNull(id);
    requireNonNull(feedName);
    requireNonNull(title);
    requireNonNull(link);
    requireNonNull(publishedAt);
  }
}
