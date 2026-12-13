package ee.fakeplastictrees.morningcoffee.brief;

/// Returns a fixed brief for development.
final class DummyBriefGenerator implements BriefGenerator {
  @Override
  public String generate(String feedEntries) {
    return "dummy brief";
  }
}
