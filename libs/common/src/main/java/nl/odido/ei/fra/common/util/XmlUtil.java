package nl.odido.ei.fra.common.util;

/** XML helpers shared by backend-payload mappers. */
public final class XmlUtil {

  private XmlUtil() {}

  /** Escapes the five XML entities so {@code value} can be embedded in element content safely. */
  public static String escapeXml(String value) {
    if (value == null) {
      return "";
    }
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;");
  }
}
