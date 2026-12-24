package nl.odido.ei.fra.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CommonUtilTest {

  @Test
  void escapeXmlEscapesAllFiveEntitiesAndToleratesNull() {
    assertEquals("&amp;&lt;&gt;&quot;&apos;", XmlUtil.escapeXml("&<>\"'"));
    assertEquals("", XmlUtil.escapeXml(null));
  }

  @Test
  void normalizeOptionalStripsAndNullsBlank() {
    assertEquals("abc", CommonUtil.normalizeOptional("  abc "));
    assertNull(CommonUtil.normalizeOptional("   "));
    assertNull(CommonUtil.normalizeOptional(null));
  }

  @Test
  void currentBackendTimestampHasMillisAndOffset() {
    assertTrue(
        CommonUtil.currentBackendTimestamp()
            .matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}[+-]\\d{2}:\\d{2}"));
  }

  @Test
  void operationRegistryResolvesFraEndpointOnly() {
    assertEquals(
        "MultibrandUsageandlocationdataGather_1",
        OperationRegistry.resolve("/fra/api/v1/brands/usage-and-locations"));
    assertNull(OperationRegistry.resolve("/q/health"));
    assertNull(OperationRegistry.resolve(null));
  }
}
