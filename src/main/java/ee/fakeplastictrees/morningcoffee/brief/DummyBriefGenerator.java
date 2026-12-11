package ee.fakeplastictrees.morningcoffee.brief;

import java.util.UUID;

/// Accepts scheduled requests without publishing a brief or calling an external provider.
final class DummyBriefGenerator implements BriefGenerator {
  @Override
  public void generate(String feedEntries, UUID lastEntryId) {
    // Dummy generation is intentionally a no-op.
  }
}
