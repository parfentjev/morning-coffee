package ee.fakeplastictrees.morningcoffee.brief;

import java.time.OffsetDateTime;
import java.util.UUID;

public record BriefDto(OffsetDateTime publishedAt, String body, UUID lastEntryfId) {}
