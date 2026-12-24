package nl.odido.ei.fra.common.exception;

import static nl.odido.ei.fra.common.constants.CommonConstants.*;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import jakarta.annotation.Priority;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Renders every rejected client payload as the same standard validation error, so API consumers
 * cannot tell which stage rejected it:
 *
 * <pre>{@code
 * {"error": {"code": 22, "text": "One or more fields are invalid. Invalid fields: msisdn"}}
 * }</pre>
 *
 * <ul>
 *   <li><b>this mapper</b> - the body bound cleanly but a Bean Validation constraint failed;
 *   <li>{@link MismatchedInputExceptionMapper} - Jackson could not bind the body onto the DTO, so
 *       Bean Validation never ran (e.g. a wrong JSON type or an unknown property).
 * </ul>
 *
 * <p>Both are registered with a higher priority than the Quarkus defaults. Raw exception messages
 * are never echoed because they can contain submitted payload fragments (e.g. MSISDN).
 */
@Provider
@Priority(Priorities.USER - 100)
public class ConstraintViolationExceptionMapper
    implements ExceptionMapper<ConstraintViolationException> {

  @Override
  public Response toResponse(ConstraintViolationException exception) {
    List<String> propertyPaths =
        exception.getConstraintViolations().stream()
            .map(ConstraintViolationExceptionMapper::propertyPath)
            .toList();

    return ValidationErrors.badRequest(propertyPaths);
  }

  private static String propertyPath(ConstraintViolation<?> violation) {
    return violation.getPropertyPath() == null ? "" : violation.getPropertyPath().toString();
  }

  /** Translates Jackson request-binding failures into the standard validation error. */
  @Provider
  @Priority(Priorities.USER - 100)
  public static class MismatchedInputExceptionMapper
      implements ExceptionMapper<MismatchedInputException> {

    @Override
    public Response toResponse(MismatchedInputException exception) {
      return ValidationErrors.badRequest(rejectedFieldNames(exception));
    }

    /** Closest named property in the Jackson path, skipping collection indices. */
    private static List<String> rejectedFieldNames(MismatchedInputException exception) {
      List<JsonMappingException.Reference> path = exception.getPath();
      if (path == null || path.isEmpty()) {
        return List.of();
      }
      for (int i = path.size() - 1; i >= 0; i--) {
        String fieldName = path.get(i).getFieldName();
        if (fieldName != null && !fieldName.isBlank()) {
          return List.of(fieldName);
        }
      }
      return List.of();
    }
  }

  /** Builds the platform-wide validation error payload shared by the mappers above. */
  public static final class ValidationErrors {

    private static final String BASE_TEXT = "One or more fields are invalid.";
    private static final String FIELDS_PREFIX = " Invalid fields: ";

    private ValidationErrors() {}

    /**
     * Builds a {@code 400 Bad Request} with error code 22.
     *
     * @param propertyPaths raw property paths (e.g. {@code body.msisdn}); may be empty
     */
    public static Response badRequest(Collection<String> propertyPaths) {
      return Response.status(Response.Status.BAD_REQUEST)
          .type(MediaType.APPLICATION_JSON)
          .entity(
              Map.of(
                  "error",
                  Map.of("code", API_ERROR_CODE_VALIDATION, "text", buildText(propertyPaths))))
          .build();
    }

    private static String buildText(Collection<String> propertyPaths) {
      List<String> invalidFields = toApiFieldNames(propertyPaths);
      if (invalidFields.isEmpty()) {
        return BASE_TEXT;
      }
      return BASE_TEXT + FIELDS_PREFIX + String.join(", ", invalidFields);
    }

    private static List<String> toApiFieldNames(Collection<String> propertyPaths) {
      if (propertyPaths == null || propertyPaths.isEmpty()) {
        return List.of();
      }
      return propertyPaths.stream()
          .filter(Objects::nonNull)
          .map(ValidationErrors::toApiFieldName)
          .filter(name -> !name.isBlank())
          .sorted(Comparator.naturalOrder())
          .collect(
              Collectors.collectingAndThen(
                  Collectors.toCollection(LinkedHashSet::new), ArrayList::new));
    }

    /** Reduces a nested property path to its leaf and maps header names onto their xAPI names. */
    private static String toApiFieldName(String propertyPath) {
      if (propertyPath.isBlank()) {
        return "";
      }
      int lastDot = propertyPath.lastIndexOf('.');
      String fieldName = lastDot >= 0 ? propertyPath.substring(lastDot + 1) : propertyPath;
      return mapToApiFieldName(fieldName);
    }

    private static String mapToApiFieldName(String fieldName) {
      return switch (fieldName) {
        case "businessComponent" -> HEADER_BUSINESS_COMPONENT;
        case "correlationId" -> HEADER_CORRELATION_ID;
        case "transactionId" -> HEADER_TRANSACTION_ID;
        case "requestId" -> HEADER_REQUEST_ID;
        case "timestamp" -> HEADER_TIMESTAMP;
        case "orgTimestamp", "originTimestamp" -> HEADER_ORG_TIMESTAMP;
        case "userId" -> HEADER_USER_ID;
        case "searchKey", "searchKeys" -> HEADER_SEARCH_KEY;
        case "channel" -> HEADER_CHANNEL;
        case "serviceProvider" -> HEADER_SERVICE_PROVIDER;
        default -> fieldName;
      };
    }
  }
}
