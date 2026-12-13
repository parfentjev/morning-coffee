package ee.fakeplastictrees.morningcoffee.brief;

import ee.fakeplastictrees.morningcoffee.common.Config;

/// Selects the configured generator for scheduled publication.
public class BriefGeneratorFactory {
  /// Creates a brief generator for the configured provider.
  ///
  /// @param config provider selection and provider-specific settings
  /// @return the selected brief generator
  /// @throws IllegalArgumentException if the provider is unknown or its configuration is invalid
  public static BriefGenerator get(Config.Brief.Generator config)
      throws IllegalArgumentException {
    return switch (Provider.valueOf(config.provider())) {
      case DUMMY -> new DummyBriefGenerator();
      case ANTHROPIC -> new AnthropicBriefGenerator(config.anthropic());
    };
  }

  private enum Provider {
    DUMMY,
    ANTHROPIC
  }
}
