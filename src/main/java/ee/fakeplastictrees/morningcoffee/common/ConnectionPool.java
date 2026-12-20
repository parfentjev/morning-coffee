package ee.fakeplastictrees.morningcoffee.common;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;

public final class ConnectionPool implements Closeable {
  private final HikariDataSource dataSource;

  /// Opens the SQLite database and initializes its schema before workers start.
  public ConnectionPool(String path) throws IOException, SQLException {
    String schema;
    try (var resource = ConnectionPool.class.getResourceAsStream("/schema.sql")) {
      if (resource == null) {
        throw new IOException("missing database schema resource");
      }
      schema = new String(resource.readAllBytes(), StandardCharsets.UTF_8);
    }

    var config = new HikariConfig();
    config.setJdbcUrl("jdbc:sqlite:" + path);
    config.addDataSourceProperty("foreign_keys", "true");
    config.addDataSourceProperty("busy_timeout", "5000");
    config.setMinimumIdle(1);
    config.setMaximumPoolSize(4);
    dataSource = new HikariDataSource(config);
    try (var connection = dataSource.getConnection();
        var statement = connection.createStatement()) {
      try (var mode = statement.executeQuery("pragma journal_mode = wal")) {
        if (!mode.next() || !"wal".equalsIgnoreCase(mode.getString(1))) {
          throw new SQLException("could not enable SQLite write-ahead logging");
        }
      }
      connection.setAutoCommit(false);
      for (var sql : schema.split(";")) {
        if (!sql.isBlank()) {
          statement.executeUpdate(sql);
        }
      }
      connection.commit();
    } catch (SQLException e) {
      dataSource.close();
      throw new SQLException("failed to initialize SQLite database at " + path, e);
    }
  }

  /// Borrows a database connection from the pool.
  public Connection getConnection() throws SQLException {
    return dataSource.getConnection();
  }

  @Override
  public void close() {
    dataSource.close();
  }
}
