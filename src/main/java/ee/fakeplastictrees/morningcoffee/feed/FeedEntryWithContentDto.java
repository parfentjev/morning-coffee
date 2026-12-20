package ee.fakeplastictrees.morningcoffee.feed;

import java.time.OffsetDateTime;

/// A feed entry and its optional stored content.
public record FeedEntryWithContentDto(
    long id,
    String feedName,
    String title,
    String link,
    OffsetDateTime publishedAt,
    String body,
    String bodyContentType) {}
