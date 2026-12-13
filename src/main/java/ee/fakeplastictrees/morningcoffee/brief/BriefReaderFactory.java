package ee.fakeplastictrees.morningcoffee.brief;

/// Creates readers for published briefs.
public final class BriefReaderFactory {
  private BriefReaderFactory() {}

  /// Returns a reader backed by the supplied repository.
  public static BriefReader get(BriefRepository repository) {
    return new DefaultBriefReader(repository);
  }
}
