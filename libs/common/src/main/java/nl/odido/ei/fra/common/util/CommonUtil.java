package nl.odido.ei.fra.common.util;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import nl.odido.ei.fra.common.constants.CommonConstants;
import org.apache.commons.lang3.StringUtils;

/** Shared static helpers for the fra-platform. */
public final class CommonUtil {

  /** Netherlands timezone (Europe/Amsterdam): CET (+01:00) in winter, CEST (+02:00) in summer. */
  private static final ZoneId NETHERLANDS_ZONE = ZoneId.of("Europe/Amsterdam");

  private CommonUtil() {}

  /** Returns the given string, or an empty string if null. */
  public static String nullSafe(String value) {
    return value == null ? "" : value;
  }

  /** Strips surrounding whitespace; returns null if the input is null or blank. */
  public static String normalizeOptional(String value) {
    if (StringUtils.isBlank(value)) {
      return null;
    }
    return value.strip();
  }

  /**
   * Returns the current time in the Netherlands timezone, formatted with {@link
   * CommonConstants#BACKEND_TIMESTAMP_FORMATTER} (e.g. {@code 2026-07-31T14:30:00.123+02:00}).
   */
  public static String currentBackendTimestamp() {
    return OffsetDateTime.now(NETHERLANDS_ZONE).format(CommonConstants.BACKEND_TIMESTAMP_FORMATTER);
  }
}
