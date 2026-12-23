package nl.odido.ei.fra.common.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class ConstraintViolationExceptionMapperTest {

  @Test
  void rendersLeafFieldsSortedAndHeadersAsXapiNames() {
    Response response =
        new ConstraintViolationExceptionMapper()
            .toResponse(
                new ConstraintViolationException(
                    Set.of(violation("body.msisdn"), violation("headers.correlationId"))));

    assertEquals(400, response.getStatus());
    assertEquals(MediaType.APPLICATION_JSON_TYPE, response.getMediaType());
    assertEquals(
        "One or more fields are invalid. Invalid fields: msisdn, xAPI-correlationID",
        errorText(response));
    assertEquals(22, errorCode(response));
  }

  @Test
  void rendersBaseTextWhenNoFieldIsKnown() {
    Response response =
        new ConstraintViolationExceptionMapper()
            .toResponse(new ConstraintViolationException(Set.of()));

    assertEquals("One or more fields are invalid.", errorText(response));
  }

  @Test
  void mismatchedInputReportsClosestNamedFieldWithoutEchoingPayload() {
    MismatchedInputException exception =
        MismatchedInputException.from(null, String.class, "secret +31612345678");
    exception.prependPath(new JsonMappingException.Reference(null, "msisdn"));
    exception.prependPath(new JsonMappingException.Reference(null, 0));

    Response response =
        new ConstraintViolationExceptionMapper.MismatchedInputExceptionMapper()
            .toResponse(exception);

    assertEquals(400, response.getStatus());
    assertEquals("One or more fields are invalid. Invalid fields: msisdn", errorText(response));
  }

  private static ConstraintViolation<?> violation(String propertyPath) {
    ConstraintViolation<?> violation = Mockito.mock(ConstraintViolation.class);
    Path path = Mockito.mock(Path.class);
    Mockito.when(path.toString()).thenReturn(propertyPath);
    Mockito.when(violation.getPropertyPath()).thenReturn(path);
    return violation;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> error(Response response) {
    return (Map<String, Object>) ((Map<String, Object>) response.getEntity()).get("error");
  }

  private static String errorText(Response response) {
    String text = (String) error(response).get("text");
    assertTrue(!text.contains("secret"));
    return text;
  }

  private static int errorCode(Response response) {
    return (Integer) error(response).get("code");
  }
}
