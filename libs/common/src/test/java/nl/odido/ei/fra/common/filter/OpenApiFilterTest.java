package nl.odido.ei.fra.common.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.Operation;
import org.eclipse.microprofile.openapi.models.parameters.Parameter;
import org.junit.jupiter.api.Test;

class OpenApiFilterTest {

  private static final Set<String> XAPI_HEADERS =
      Set.of(
          "xAPI-correlationID",
          "xAPI-transactionID",
          "xAPI-requestID",
          "xAPI-timestamp",
          "xAPI-orgTimestamp",
          "xAPI-businessComponent",
          "xAPI-userID",
          "xAPI-channel",
          "xAPI-serviceProvider");

  private static Operation operation(String... statuses) {
    Operation operation = OASFactory.createOperation();
    operation.responses(OASFactory.createAPIResponses());
    for (String status : statuses) {
      operation
          .getResponses()
          .addAPIResponse(status, OASFactory.createAPIResponse().description("declared"));
    }
    return operation;
  }

  @Test
  void addsEveryXapiRequestHeaderAsAStringHeaderParameter() {
    Operation operation = operation("200");

    new OpenApiFilter().filterOperation(operation);

    Set<String> headers =
        operation.getParameters().stream()
            .filter(p -> Parameter.In.HEADER.equals(p.getIn()))
            .map(Parameter::getName)
            .collect(Collectors.toSet());
    assertEquals(XAPI_HEADERS, headers);
  }

  @Test
  void enrichesExistingHeaderParameterWithoutDuplicatingIt() {
    Operation operation = operation("200");
    operation.addParameter(
        OASFactory.createParameter().name("xAPI-correlationID").in(Parameter.In.HEADER));

    new OpenApiFilter().filterOperation(operation);

    List<Parameter> correlation =
        operation.getParameters().stream()
            .filter(p -> "xAPI-correlationID".equals(p.getName()))
            .toList();
    assertEquals(1, correlation.size());
    assertNotNull(correlation.get(0).getDescription());
    assertNotNull(correlation.get(0).getSchema());
  }

  @Test
  void addsXapiResponseHeadersOnlyToSuccessResponses() {
    Operation operation = operation("204", "400");

    new OpenApiFilter().filterOperation(operation);

    var responses = operation.getResponses().getAPIResponses();
    assertTrue(responses.get("204").getHeaders().keySet().containsAll(XAPI_HEADERS));
    assertTrue(
        responses.get("400").getHeaders() == null || responses.get("400").getHeaders().isEmpty());
  }

  @Test
  void addsStandardErrorResponsesAndSkipsExcludedStatuses() {
    Operation operation = operation("204");

    new OpenApiFilter().filterOperation(operation);

    Set<String> statuses = operation.getResponses().getAPIResponses().keySet();
    assertTrue(statuses.containsAll(Set.of("204", "400", "500")), statuses.toString());
    for (String excluded : Set.of("401", "403", "408", "409")) {
      assertFalse(statuses.contains(excluded), excluded);
    }
  }

  @Test
  void documentsValidationErrorExampleOn400() {
    Operation operation = operation("204");

    new OpenApiFilter().filterOperation(operation);

    var content = operation.getResponses().getAPIResponse("400").getContent();
    assertEquals(
        "#/components/schemas/ErrorResponse",
        content.getMediaType("application/json").getSchema().getRef());
    assertTrue(content.getMediaType("application/json").getExample().toString().contains("22"));
  }

  @Test
  void keepsDeclaredResponseAndFillsMissingErrorContent() {
    Operation operation = operation("400");

    new OpenApiFilter().filterOperation(operation);

    var response = operation.getResponses().getAPIResponse("400");
    assertEquals("Bad Request", response.getDescription());
    assertNotNull(response.getContent().getMediaType("application/json"));
  }

  @Test
  void registersErrorSchemasOnce() {
    OpenAPI openAPI = OASFactory.createOpenAPI();
    OpenApiFilter filter = new OpenApiFilter();

    filter.filterOpenAPI(openAPI);
    filter.filterOpenAPI(openAPI);

    var schemas = openAPI.getComponents().getSchemas();
    assertEquals(Set.of("Error", "ErrorResponse"), schemas.keySet());
    assertTrue(schemas.get("Error").getRequired().containsAll(List.of("code", "text")));
    assertEquals(
        "#/components/schemas/Error",
        schemas.get("ErrorResponse").getProperties().get("error").getRef());
  }
}
