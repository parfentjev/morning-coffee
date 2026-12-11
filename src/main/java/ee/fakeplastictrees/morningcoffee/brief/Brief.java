package ee.fakeplastictrees.morningcoffee.brief;

import java.time.OffsetDateTime;
import java.util.UUID;

record Brief(OffsetDateTime publishedAt, String body, UUID lastEntryfId) {}
