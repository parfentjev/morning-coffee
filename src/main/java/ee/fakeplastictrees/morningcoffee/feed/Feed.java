package ee.fakeplastictrees.morningcoffee.feed;

import static java.util.Objects.requireNonNull;

import java.time.Duration;

/// Identifies a configured feed.
///
/// @param id feed identifier
/// @param url feed URL
/// @param requestTimeout timeout for the HTTP request
record Feed(long id, String url, Duration requestTimeout) {
  Feed {
    requireNonNull(url);
    requireNonNull(requestTimeout);
  }
}
