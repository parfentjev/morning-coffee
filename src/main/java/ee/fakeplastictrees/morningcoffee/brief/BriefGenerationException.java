package ee.fakeplastictrees.morningcoffee.brief;

import java.io.Serial;

/// Signals a failure while generating or storing a brief.
public class BriefGenerationException extends Exception {
  @Serial private static final long serialVersionUID = 1L;

  BriefGenerationException(String message) {
    super(message);
  }

  BriefGenerationException(String message, Exception cause) {
    super(message, cause);
  }
}
