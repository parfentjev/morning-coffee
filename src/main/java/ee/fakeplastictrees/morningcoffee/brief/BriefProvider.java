package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.RepositoryException;
import java.util.List;

/// Brief retrieval.
public interface BriefProvider {
  /// Retrieves the most recently published briefs.
  ///
  /// @param n maximum number of briefs to return
  /// @return up to `n` briefs, or an empty list if none are available
  /// @throws RepositoryException if stored briefs cannot be read
  List<BriefDto> latest(int n) throws RepositoryException;
}
