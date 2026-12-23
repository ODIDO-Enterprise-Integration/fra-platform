package nl.odido.ei.fra.common.filter;

import static nl.odido.ei.fra.common.constants.CommonConstants.*;

import jakarta.ws.rs.core.Response;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.errors.runtime.response.ErrorResponse;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.Operation;
import org.eclipse.microprofile.openapi.models.headers.Header;
import org.eclipse.microprofile.openapi.models.media.Content;
import org.eclipse.microprofile.openapi.models.media.Schema;
import org.eclipse.microprofile.openapi.models.parameters.Parameter;
import org.eclipse.microprofile.openapi.models.responses.APIResponse;

/**
 * OpenAPI filter that adds to every operation:
 *
 * <ul>
 *   <li>the common xAPI request headers (as parameters);
 *   <li>the common xAPI response headers on every 2xx response;
 *   <li>the standard error schemas, derived from the {@link ErrorResponse} record;
 *   <li>the standard error responses, derived from the {@link ErrorCode} enum.
 * </ul>
 *
 * <p>Error definitions are derived at startup from the Odido error framework, so new {@link
 * ErrorCode} values show up in the generated specification without manual updates. Registered via
 * {@code mp.openapi.filter}.
 */
public class OpenApiFilter implements OASFilter {

  private record HeaderDef(String name, String description, String example) {}

  private static final List<HeaderDef> XAPI_HEADERS =
      List.of(
          new HeaderDef(
              HEADER_CORRELATION_ID,
              "Correlation ID for request tracing",
              "f47ac10b58cc4372a5670e02b2c3d479"),
          new HeaderDef(
              HEADER_TRANSACTION_ID, "Transaction ID", "7c9e6679742540de944be07fc1f90ae7"),
          new HeaderDef(HEADER_REQUEST_ID, "Request ID", null),
          new HeaderDef(HEADER_TIMESTAMP, "Request timestamp", null),
          new HeaderDef(HEADER_ORG_TIMESTAMP, "Original timestamp", null),
          new HeaderDef(HEADER_BUSINESS_COMPONENT, "Business component identifier", null),
          new HeaderDef(HEADER_USER_ID, "User ID", null),
          new HeaderDef(HEADER_CHANNEL, "Originating channel", null),
          new HeaderDef(HEADER_SERVICE_PROVIDER, "Originating service provider", null));

  private record ErrorResponseDef(String statusCode, String description, String exampleText) {}

  /** HTTP statuses that are NOT added as standard error responses (handled externally). */
  private static final Set<Integer> EXCLUDED_HTTP_STATUSES = Set.of(401, 403, 408, 409);

  private static final String ERROR_SCHEMA_NAME = ErrorResponse.Error.class.getSimpleName();
  private static final String ERROR_RESPONSE_SCHEMA_NAME = ErrorResponse.class.getSimpleName();
  private static final String ERROR_RESPONSE_SCHEMA_REF =
      "#/components/schemas/" + ERROR_RESPONSE_SCHEMA_NAME;

  private static final String VALIDATION_EXAMPLE_TEXT =
      "One or more fields are invalid. Invalid fields: {fieldNames}";

  private static final List<ErrorResponseDef> STANDARD_ERROR_RESPONSES =
      buildStandardErrorResponses();

  private static List<ErrorResponseDef> buildStandardErrorResponses() {
    Map<String, ErrorResponseDef> seen = new LinkedHashMap<>();
    for (ErrorCode errorCode : ErrorCode.values()) {
      if (EXCLUDED_HTTP_STATUSES.contains(errorCode.httpStatus())) {
        continue;
      }
      String status = String.valueOf(errorCode.httpStatus());
      seen.putIfAbsent(
          status,
          new ErrorResponseDef(
              status, httpReasonPhrase(errorCode.httpStatus()), errorCode.message()));
    }
    // 400 is rendered by ConstraintViolationExceptionMapper, not by the framework message
    if (seen.containsKey("400")) {
      seen.put("400", new ErrorResponseDef("400", "Bad Request", VALIDATION_EXAMPLE_TEXT));
    }
    return new ArrayList<>(seen.values());
  }

  private static String httpReasonPhrase(int status) {
    Response.Status reason = Response.Status.fromStatusCode(status);
    if (reason != null) {
      return reason.getReasonPhrase();
    }
    return status == 422 ? "Unprocessable Entity" : "Error";
  }

  @Override
  public void filterOpenAPI(OpenAPI openAPI) {
    registerErrorSchemas(openAPI);
  }

  @Override
  public Operation filterOperation(Operation operation) {
    addOrEnrichRequestHeaders(operation);
    addResponseHeaders(operation);
    addStandardErrorResponses(operation);
    return operation;
  }

  private void registerErrorSchemas(OpenAPI openAPI) {
    if (openAPI.getComponents() == null) {
      openAPI.setComponents(OASFactory.createComponents());
    }

    Map<String, Schema> schemas = openAPI.getComponents().getSchemas();
    if (schemas == null || !schemas.containsKey(ERROR_SCHEMA_NAME)) {
      openAPI
          .getComponents()
          .addSchema(ERROR_SCHEMA_NAME, buildSchemaFromRecord(ErrorResponse.Error.class));
    }

    schemas = openAPI.getComponents().getSchemas();
    if (schemas == null || !schemas.containsKey(ERROR_RESPONSE_SCHEMA_NAME)) {
      openAPI
          .getComponents()
          .addSchema(ERROR_RESPONSE_SCHEMA_NAME, buildSchemaFromRecord(ErrorResponse.class));
    }
  }

  /** Builds a schema from a record: every component is a required property. */
  private Schema buildSchemaFromRecord(Class<? extends Record> recordClass) {
    Schema schema = OASFactory.createSchema().type(List.of(Schema.SchemaType.OBJECT));
    List<String> requiredFields = new ArrayList<>();

    for (RecordComponent component : recordClass.getRecordComponents()) {
      requiredFields.add(component.getName());
      schema.addProperty(component.getName(), mapComponentToSchema(component));
    }
    return schema.required(requiredFields);
  }

  private Schema mapComponentToSchema(RecordComponent component) {
    Class<?> type = component.getType();
    if (type == Integer.class || type == int.class) {
      Schema schema = OASFactory.createSchema().type(List.of(Schema.SchemaType.INTEGER));
      if ("code".equals(component.getName())) {
        schema
            .description("Numeric error code (not HTTP status)")
            .examples(List.of(API_ERROR_CODE_VALIDATION));
      }
      return schema;
    }
    if (type == String.class) {
      Schema schema = OASFactory.createSchema().type(List.of(Schema.SchemaType.STRING));
      if ("text".equals(component.getName())) {
        schema
            .description("Human-readable error message")
            .examples(List.of(VALIDATION_EXAMPLE_TEXT));
      }
      return schema;
    }
    if (type.isRecord()) {
      return OASFactory.createSchema().ref("#/components/schemas/" + type.getSimpleName());
    }
    return OASFactory.createSchema().type(List.of(Schema.SchemaType.OBJECT));
  }

  private void addStandardErrorResponses(Operation operation) {
    if (operation.getResponses() == null) {
      operation.responses(OASFactory.createAPIResponses());
    }

    for (ErrorResponseDef errorDef : STANDARD_ERROR_RESPONSES) {
      Map<String, APIResponse> existing = operation.getResponses().getAPIResponses();

      if (existing != null && existing.containsKey(errorDef.statusCode())) {
        APIResponse existingResponse = existing.get(errorDef.statusCode());
        existingResponse.description(errorDef.description());
        if (existingResponse.getContent() == null
            || existingResponse.getContent().getMediaType("application/json") == null) {
          existingResponse.content(createErrorContent(errorDef.exampleText()));
        }
        continue;
      }

      operation
          .getResponses()
          .addAPIResponse(
              errorDef.statusCode(),
              OASFactory.createAPIResponse()
                  .description(errorDef.description())
                  .content(createErrorContent(errorDef.exampleText())));
    }
  }

  private Content createErrorContent(String exampleText) {
    return OASFactory.createContent()
        .addMediaType(
            "application/json",
            OASFactory.createMediaType()
                .schema(OASFactory.createSchema().ref(ERROR_RESPONSE_SCHEMA_REF))
                .example(
                    Map.of(
                        "error", Map.of("code", API_ERROR_CODE_VALIDATION, "text", exampleText))));
  }

  private Schema createStringSchema() {
    return OASFactory.createSchema().type(List.of(Schema.SchemaType.STRING));
  }

  private void addOrEnrichRequestHeaders(Operation operation) {
    List<Parameter> params = operation.getParameters();

    for (HeaderDef header : XAPI_HEADERS) {
      Parameter existing = findParameter(params, header.name());
      if (existing != null) {
        enrichExistingParameter(existing, header);
      } else {
        operation.addParameter(createHeaderParameter(header));
      }
    }
  }

  private void enrichExistingParameter(Parameter existing, HeaderDef header) {
    if (existing.getDescription() == null || existing.getDescription().isBlank()) {
      existing.description(header.description());
    }
    if (existing.getExample() == null && header.example() != null) {
      existing.example(header.example());
    }
    if (existing.getSchema() == null) {
      existing.schema(createStringSchema());
    }
  }

  private Parameter createHeaderParameter(HeaderDef header) {
    Parameter parameter =
        OASFactory.createParameter()
            .name(header.name())
            .in(Parameter.In.HEADER)
            .description(header.description())
            .schema(createStringSchema());

    if (header.example() != null) {
      parameter.example(header.example());
    }
    return parameter;
  }

  private void addResponseHeaders(Operation operation) {
    if (operation.getResponses() == null) {
      return;
    }

    for (Map.Entry<String, APIResponse> entry :
        operation.getResponses().getAPIResponses().entrySet()) {
      if (!entry.getKey().startsWith("2")) {
        continue;
      }

      APIResponse response = entry.getValue();
      for (HeaderDef header : XAPI_HEADERS) {
        if (hasResponseHeader(response, header.name())) {
          continue;
        }
        Header responseHeader =
            OASFactory.createHeader()
                .description(header.description())
                .schema(createStringSchema());
        response.addHeader(header.name(), responseHeader);
      }
    }
  }

  private Parameter findParameter(List<Parameter> params, String name) {
    if (params == null) {
      return null;
    }
    return params.stream()
        .filter(p -> name.equals(p.getName()) && Parameter.In.HEADER.equals(p.getIn()))
        .findFirst()
        .orElse(null);
  }

  private boolean hasResponseHeader(APIResponse response, String name) {
    return response.getHeaders() != null && response.getHeaders().containsKey(name);
  }
}
