package ee.fakeplastictrees.morningcoffee.feed;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import ee.fakeplastictrees.morningcoffee.common.ConnectionPool;
import ee.fakeplastictrees.morningcoffee.common.RepositoryException;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// Provides SQLite persistence for feeds and feed entries.
///
/// Each operation opens and closes its own database connection and JDBC resources.
final class SqliteFeedRepository {
  private final ConnectionPool connectionPool;

  /// Creates a feed repository backed by the supplied connection pool.
  ///
  /// @param connectionPool pool used for feed reads and writes
  SqliteFeedRepository(ConnectionPool connectionPool) {
    this.connectionPool = connectionPool;
  }

  /// Returns feeds enabled for polling.
  ///
  /// @return enabled feeds
  /// @throws RepositoryException if feeds cannot be retrieved
  List<Feed> getFeeds() throws RepositoryException {
    var feeds = new ArrayList<Feed>();
    var sql =
        """
        select id, url, request_timeout_seconds from feeds where enabled = true
        """;
    try (var connection = connectionPool.getConnection();
        var statement = connection.prepareStatement(sql);
        var result = statement.executeQuery()) {
      while (result.next()) {
        var id = result.getLong("id");
        var url = result.getString("url");
        var timeout = Duration.ofSeconds(result.getInt("request_timeout_seconds"));

        feeds.add(new Feed(id, url, timeout));
      }
    } catch (SQLException e) {
      throw new RepositoryException("failed to select feeds", e);
    }

    return feeds;
  }

  /// Saves a list of feed entries. This operation is idempotent and entries with the same feed and
  /// external ID won't be inserted twice. Missing optional content is filled atomically; existing
  /// content and metadata are preserved.
  ///
  /// @param entries feed entry list to save
  /// @throws RepositoryException if feed entries cannot be saved
  void saveFeedEntries(List<FeedEntry> entries) throws RepositoryException {
    var entrySql =
        """
        insert into entries(external_id, published_at, feed_id, title, link)
        values(?, ?, ?, ?, ?)
        on conflict(external_id, feed_id) do nothing
        """;

    var contentSql =
        """
        insert into entry_contents(entry_id, body, body_content_type)
        select id, ?, ? from entries where external_id = ? and feed_id = ?
        on conflict(entry_id) do nothing
        """;

    try (var connection = connectionPool.getConnection();
        var statement = connection.prepareStatement(entrySql);
        var contentStatement = connection.prepareStatement(contentSql)) {
      try {
        connection.setAutoCommit(false);
        for (var entry : entries) {
          statement.setString(1, entry.externalId());
          statement.setLong(2, entry.publishedAt().toInstant().toEpochMilli());
          statement.setLong(3, entry.feedId());
          statement.setString(4, entry.title());
          statement.setString(5, entry.link());
          statement.addBatch();
        }

        statement.executeBatch();
        for (var entry : entries) {
          if (entry.body() != null) {
            contentStatement.setString(1, entry.body());
            contentStatement.setString(2, entry.bodyContentType());
            contentStatement.setString(3, entry.externalId());
            contentStatement.setLong(4, entry.feedId());
            contentStatement.addBatch();
          }
        }

        contentStatement.executeBatch();
        connection.commit();
      } catch (SQLException e) {
        try {
          connection.rollback();
        } catch (SQLException rollbackException) {
          e.addSuppressed(rollbackException);
        }

        throw e;
      }
    } catch (SQLException e) {
      throw new RepositoryException("failed to save feed entries and optional content", e);
    }
  }

  /// Returns the latest feed entries in descending entry ID order.
  ///
  /// @param n maximum number of entries to return
  /// @return up to `n` latest feed entries
  /// @throws RepositoryException if feed entries cannot be retrieved
  List<FeedEntryDto> getEntries(int n) throws RepositoryException {
    var entries = new ArrayList<FeedEntryDto>();
    var sql =
        """
        select
        f.name as "feed_name",
        e.id as "entry_id", e.title as "entry_title", e.link as "entry_link", e.published_at as "entry_published_at"
        from entries e
        join feeds f on f.id = e.feed_id
        where f.enabled = true
        order by e.id desc limit ?;
        """;
    try (var connection = connectionPool.getConnection();
        var statement = connection.prepareStatement(sql)) {
      statement.setInt(1, n);
      try (var result = statement.executeQuery()) {
        while (result.next()) {
          var id = result.getLong("entry_id");
          var feedName = result.getString("feed_name");
          var title = result.getString("entry_title");
          var link = result.getString("entry_link");
          var publishedAt =
              Instant.ofEpochMilli(result.getLong("entry_published_at")).atOffset(ZoneOffset.UTC);

          var entry = new FeedEntryDto(id, feedName, title, link, publishedAt);
          entries.add(entry);
        }
      }
    } catch (SQLException e) {
      throw new RepositoryException("failed to select feed entries", e);
    }

    return entries;
  }

  /// Returns entries from enabled feeds for brief generation, in ascending entry ID order.
  ///
  /// @param checkpoint exclusive entry ID after which to resume, or empty to select all eligible
  ///   entries
  @SuppressFBWarnings(
      value = "VA_FORMAT_STRING_USES_NEWLINE",
      justification = "SQLite treats line breaks in this query as whitespace on all platforms.")
  List<FeedEntryWithContentDto> getBriefEntries(Optional<Long> checkpoint)
      throws RepositoryException {
    var entries = new ArrayList<FeedEntryWithContentDto>();
    var afterCheckpoint = checkpoint.isPresent() ? "and e.id > ?" : "";

    var sql =
        """
        select e.id, f.name as feed_name, e.title, e.link, e.published_at,
               c.body, c.body_content_type
        from entries e
        join feeds f on f.id = e.feed_id
        left join entry_contents c on c.entry_id = e.id
        where f.enabled = true %s
        order by e.id asc
        """
            .formatted(afterCheckpoint);

    try (var connection = connectionPool.getConnection();
        var statement = connection.prepareStatement(sql)) {
      if (checkpoint.isPresent()) {
        statement.setLong(1, checkpoint.orElseThrow());
      }

      try (var result = statement.executeQuery()) {
        while (result.next()) {
          entries.add(
              new FeedEntryWithContentDto(
                  result.getLong("id"),
                  result.getString("feed_name"),
                  result.getString("title"),
                  result.getString("link"),
                  Instant.ofEpochMilli(result.getLong("published_at")).atOffset(ZoneOffset.UTC),
                  result.getString("body"),
                  result.getString("body_content_type")));
        }
      }
    } catch (SQLException e) {
      throw new RepositoryException("failed to select feed entries and their content", e);
    }

    return entries;
  }
}
