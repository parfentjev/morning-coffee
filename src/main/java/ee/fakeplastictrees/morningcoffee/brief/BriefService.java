package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.RepositoryException;
import java.util.List;
import java.util.UUID;

/// Provides brief generation and retrieval.
public interface BriefService {
  /// Requests a brief based on the supplied material.
  ///
  /// @param feedEntries formatted feed entries on which to base the brief
  /// @param lastEntryId newest entry ID included in the batch
  /// @throws BriefServiceException if generation or persistence fails
  void generate(String feedEntries, UUID lastEntryId) throws BriefServiceException;

  /// Retrieves the most recently published briefs.
  ///
  /// @param n maximum number of briefs to return
  /// @return up to `n` briefs, or an empty list if none are available
  /// @throws RepositoryException if stored briefs cannot be read
  List<BriefDto> latest(int n) throws RepositoryException;
}
