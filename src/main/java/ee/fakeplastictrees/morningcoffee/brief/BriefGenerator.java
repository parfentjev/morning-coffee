package ee.fakeplastictrees.morningcoffee.brief;

import java.util.UUID;

/// Brief generation.
public interface BriefGenerator {
  /// Requests a brief based on the supplied material.
  ///
  /// @param feedEntries formatted feed entries on which to base the brief
  /// @param lastEntryId newest entry ID included in the batch
  /// @throws BriefGenerationException if generation or persistence fails
  void generate(String feedEntries, UUID lastEntryId) throws BriefGenerationException;
}
