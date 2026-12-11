package ee.fakeplastictrees.morningcoffee.feed;

import ee.fakeplastictrees.morningcoffee.common.ConnectionPool;
import ee.fakeplastictrees.morningcoffee.common.RepositoryException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/// Provides access to stored feeds and their entries.
public final class FeedService {
  private final PostgresFeedRepository repository;

  public FeedService(ConnectionPool pool) {
    this.repository = new PostgresFeedRepository(pool);
  }

  /// Returns up to `n` entries from enabled feeds, newest entry ID first.
  public List<FeedEntryDto> getEntries(int n) throws RepositoryException {
    return repository.getEntries(n);
  }

  /// Returns all eligible entries after the optional checkpoint, oldest entry ID first.
  ///
  /// @param checkpoint exclusive entry ID after which to resume, or empty to read from the beginning
  /// @throws RepositoryException if the entries cannot be read
  public List<FeedEntryWithContentDto> getBriefEntries(Optional<UUID> checkpoint)
      throws RepositoryException {
    return repository.getBriefEntries(checkpoint);
  }

  List<Feed> getFeeds() throws RepositoryException {
    return repository.getFeeds();
  }

  void saveFeedEntries(List<FeedEntry> entries) throws RepositoryException {
    repository.saveFeedEntries(entries);
  }
}
