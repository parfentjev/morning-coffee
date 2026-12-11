package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.RepositoryException;
import java.util.List;

/// Retrieves published briefs from the shared repository.
public class DefaultBriefProvider implements BriefProvider {
  private final BriefRepository repository;

  /// @param repository storage to query for published briefs
  public DefaultBriefProvider(BriefRepository repository) {
    this.repository = repository;
  }

  @Override
  public List<BriefDto> latest(int n) throws RepositoryException {
    return repository.latest(n).stream().map(Mapper::briefToBriefDto).toList();
  }
}
