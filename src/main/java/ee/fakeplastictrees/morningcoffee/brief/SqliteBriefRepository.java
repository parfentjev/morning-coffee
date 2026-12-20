package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.ConnectionPool;
import ee.fakeplastictrees.morningcoffee.common.RepositoryException;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

public class SqliteBriefRepository implements BriefRepository {
  private final ConnectionPool pool;

  /// Creates a repository for briefs stored in SQLite.
  ///
  /// @param pool connection pool used for reads and writes
  public SqliteBriefRepository(ConnectionPool pool) {
    this.pool = pool;
  }

  @Override
  public void save(Brief brief) throws RepositoryException {
    var sql =
        """
        insert into briefs(published_at, body, last_entry_id) values(?, ?, ?);
        """;

    try (var conn = pool.getConnection();
        var statement = conn.prepareStatement(sql)) {
      statement.setLong(1, brief.publishedAt().toInstant().toEpochMilli());
      statement.setString(2, brief.body());
      statement.setLong(3, brief.lastEntryId());
      statement.execute();
    } catch (SQLException e) {
      throw new RepositoryException("failed to save a brief", e);
    }
  }

  @Override
  public List<Brief> latest(int n) throws RepositoryException {
    var briefs = new ArrayList<Brief>();

    var sql =
        """
        select
            published_at,
            body,
            last_entry_id
        from
            briefs
        order by
            published_at desc
        limit ?
        """;

    try (var conn = pool.getConnection();
        var statement = conn.prepareStatement(sql)) {
      statement.setInt(1, n);

      try (var result = statement.executeQuery()) {
        while (result.next()) {
          var publishedAt =
              Instant.ofEpochMilli(result.getLong("published_at")).atOffset(ZoneOffset.UTC);
          var body = result.getString("body");
          var lastEntryId = result.getLong("last_entry_id");

          var brief = new Brief(publishedAt, body, lastEntryId);
          briefs.add(brief);
        }
      }
    } catch (SQLException e) {
      throw new RepositoryException("failed to select latest briefs", e);
    }

    return briefs;
  }
}
