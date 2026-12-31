package ee.fakeplastictrees.morningcoffee.webserver.render;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/// Loads the application's static resources at startup.
public final class StaticResourceService {
  private StaticResourceService() {}

  /// Loads each resource and maps its media type and bytes to the caller's representation.
  public static <T> Map<String, T> init(BiFunction<String, byte[], T> mapper) throws IOException {
    var resources = new HashMap<String, T>();
    for (var filename : List.of("favicon.png", "main.css", "main.js")) {
      var resource = ResourceManager.loadResource("static/%s".formatted(filename));
      resources.put(filename, mapper.apply(resource.contentType(), resource.contents()));
    }
    return Map.copyOf(resources);
  }
}
