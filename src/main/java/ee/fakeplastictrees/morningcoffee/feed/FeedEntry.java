package ee.fakeplastictrees.morningcoffee.feed;

import static java.util.Objects.requireNonNull;

import java.time.OffsetDateTime;

/// Represents a feed entry fetched for persistence. Body preserves untrusted publisher markup; both
/// body and reported content type may be null.
record FeedEntry(
    String externalId,
    OffsetDateTime publishedAt,
    long feedId,
    String title,
    String link,
    String body,
    String bodyContentType) {
  FeedEntry {
    requireNonNull(externalId);
    requireNonNull(publishedAt);
    requireNonNull(title);
    requireNonNull(link);

    if (body == null && bodyContentType != null) {
      throw new IllegalArgumentException("body content type requires a body");
    }
  }
}
