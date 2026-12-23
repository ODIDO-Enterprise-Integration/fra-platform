package nl.odido.ei.fra.v1.mapper;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.client.model.response.NacImsiHistory;
import nl.odido.ei.fra.v1.dto.request.FraRequestHeaders;
import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;
import nl.odido.ei.fra.v1.mapper.impl.FraMapperImpl;
import org.junit.jupiter.api.Test;

class FraMapperImplTest {

  private final FraMapper mapper = new FraMapperImpl();

  @Test
  void mapsHeadersAndAllImsiRecordsInOrder() {
    String xml =
        mapper.toRequestXml(
            request("B123"),
            headers(),
            List.of(
                new NacImsiHistory("204080123456789", "2026-01-01", "2026-03-31"),
                new NacImsiHistory("204080987654321", "2026-04-01", "2026-06-30")));

    assertTrue(xml.contains("<correlationID>correlation</correlationID>"));
    assertTrue(xml.contains("<requestID>request</requestID>"));
    assertTrue(xml.contains("<channel>WEB</channel>"));
    assertTrue(xml.contains("<caseID>B123</caseID>"));
    assertTrue(xml.indexOf("204080123456789") < xml.indexOf("204080987654321"));
    assertFalse(xml.contains("transactionID"));
  }

  @Test
  void emptyNacResultProducesNoImsiListElement() {
    String xml = mapper.toRequestXml(request("B123"), headers(), List.of());

    assertTrue(xml.contains("<caseID>B123</caseID>"));
    assertFalse(xml.contains("<IMSIList"));
  }

  @Test
  void omitsBlankOptionalHeadersAndEscapesValues() {
    FraRequestHeaders noOptionals =
        new FraRequestHeaders(
            "correlation",
            "request",
            "transaction",
            "2026-12-09T10:15:30+01:00",
            "2026-12-09T10:15:29+01:00",
            "SUGAR",
            null,
            " ",
            null,
            null);

    String xml = mapper.toRequestXml(request("B&<123"), noOptionals, List.of());

    assertTrue(xml.contains("<caseID>B&amp;&lt;123</caseID>"));
    assertFalse(xml.contains("<userID>"));
    assertFalse(xml.contains("<channel>"));
    assertFalse(xml.contains("<serviceProvider>"));
  }

  @Test
  void acceptsResultCodeZero() {
    assertDoesNotThrow(
        () ->
            mapper.validateSuccessResponse(
                "<RETURN_VALUE><resultCode>0</resultCode><resultText>Success</resultText>"
                    + "</RETURN_VALUE>"));
  }

  @Test
  void anyNonZeroResultIsBusinessFailureWithFraText() {
    BusinessException exception =
        failure("<resultCode>7</resultCode><resultText>Case unknown</resultText>");

    assertEquals(ErrorCode.BUSINESS_ERROR, exception.getErrorCode());
    assertEquals("Case unknown", exception.getInternalMessage());
  }

  @Test
  void nonZeroResultWithoutTextUsesDefaultText() {
    BusinessException exception = failure("<resultCode>22</resultCode>");

    assertEquals(ErrorCode.BUSINESS_ERROR, exception.getErrorCode());
    assertEquals("FRA rejected the request", exception.getInternalMessage());
  }

  @Test
  void missingOrInvalidResultCodeIsTechnicalError() {
    assertEquals(ErrorCode.INTERNAL_ERROR, failure("").getErrorCode());
    assertEquals(
        ErrorCode.INTERNAL_ERROR, failure("<resultCode>abc</resultCode>").getErrorCode());
  }

  @Test
  void malformedOrDoctypeXmlIsTechnicalError() {
    BusinessException notXml =
        assertThrows(BusinessException.class, () -> mapper.validateSuccessResponse("not xml"));
    BusinessException doctype =
        assertThrows(
            BusinessException.class,
            () ->
                mapper.validateSuccessResponse(
                    "<!DOCTYPE x [<!ENTITY e SYSTEM 'file:///x'>]><x/>"));

    assertEquals(ErrorCode.INTERNAL_ERROR, notXml.getErrorCode());
    assertEquals(ErrorCode.INTERNAL_ERROR, doctype.getErrorCode());
  }

  private BusinessException failure(String result) {
    return assertThrows(
        BusinessException.class,
        () -> mapper.validateSuccessResponse("<RETURN_VALUE>" + result + "</RETURN_VALUE>"));
  }

  private static FraUsageAndLocationsRequest request(String caseId) {
    return new FraUsageAndLocationsRequest(
        caseId, "+31612345678", "12345", "2026-01-01", "2026-06-30");
  }

  private static FraRequestHeaders headers() {
    return new FraRequestHeaders(
        "correlation",
        "request",
        "transaction",
        "2026-12-09T10:15:30+01:00",
        "2026-12-09T10:15:29+01:00",
        "SUGAR",
        "user",
        "WEB",
        "TMNL",
        List.of("ACC-123"));
  }
}
