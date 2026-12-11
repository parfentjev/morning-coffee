package ee.fakeplastictrees.morningcoffee.brief;

import java.io.Serial;

/// Signals that generation should be retried with less source material.
final class BriefSizeException extends BriefGenerationException {
  @Serial private static final long serialVersionUID = 1L;

  BriefSizeException(String message) {
    super(message);
  }

  BriefSizeException(String message, Exception cause) {
    super(message, cause);
  }
}
