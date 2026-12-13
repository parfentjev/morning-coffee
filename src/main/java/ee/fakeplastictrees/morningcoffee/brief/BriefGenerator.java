package ee.fakeplastictrees.morningcoffee.brief;

/// Brief generation.
public interface BriefGenerator {
  /// Requests a brief based on the supplied material.
  ///
  /// @param feedEntries formatted feed entries on which to base the brief
  /// @return the generated brief in Markdown
  /// @throws BriefGenerationException if the brief cannot be generated
  String generate(String feedEntries) throws BriefGenerationException;
}
