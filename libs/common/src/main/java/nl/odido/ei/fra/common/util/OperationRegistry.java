package nl.odido.ei.fra.common.util;

import static nl.odido.ei.fra.common.constants.CommonConstants.OPERATION_MULTIBRAND_USAGE_AND_LOCATION_DATA_GATHER;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Maps URI path patterns to friendly operation names for logging/observability.
 *
 * <p>Add new endpoint mappings to the {@code OPERATIONS} map. Use {@code [^/]+} as a wildcard for a
 * single path segment.
 */
public final class OperationRegistry {

  private static final Map<Pattern, String> OPERATIONS =
      Map.ofEntries(
          Map.entry(
              Pattern.compile("^/?fra/api/v1/brands/usage-and-locations$"),
              OPERATION_MULTIBRAND_USAGE_AND_LOCATION_DATA_GATHER));

  private OperationRegistry() {}

  /**
   * Resolves the operation name for a request path.
   *
   * @return the mapped operation name, or {@code null} if no mapping matches
   */
  public static String resolve(String path) {
    if (path == null) {
      return null;
    }
    for (var entry : OPERATIONS.entrySet()) {
      if (entry.getKey().matcher(path).find()) {
        return entry.getValue();
      }
    }
    return null;
  }
}
