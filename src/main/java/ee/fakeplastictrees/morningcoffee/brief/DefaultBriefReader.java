package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.RepositoryException;
import java.util.List;

/// Retrieves published briefs from the shared repository.
final class DefaultBriefReader implements BriefReader {
  private final BriefRepository repository;

  /// @param repository storage to query for published briefs
  DefaultBriefReader(BriefRepository repository) {
    this.repository = repository;
  }

  @Override
  public List<BriefDto> latest(int n) throws RepositoryException {
    return repository.latest(n).stream().map(Mapper::briefToBriefDto).toList();
  }
}
