package nl.odido.ei.fra.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.core.Response;
import java.net.SocketTimeoutException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.concurrent.TimeoutException;
import nl.odido.ei.fra.common.client.auth.TykTokenProvider;
import nl.odido.ei.fra.common.client.TykClientService;
import nl.odido.ei.fra.common.client.model.TykRequestHeaders;
import nl.odido.ei.fra.constants.ApiConstants;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.common.constants.CommonConstants;
import nl.odido.ei.fra.client.model.request.NacImsiHistoryRequest;
import nl.odido.ei.fra.client.model.response.NacImsiHistory;

@ApplicationScoped
public class NacServiceClient {

  private final TykClientService tykClientService;
  private final TykTokenProvider tokenProvider;
  private final ObjectMapper objectMapper;

  @Inject
  public NacServiceClient(
      TykClientService tykClientService,
      TykTokenProvider tokenProvider,
      ObjectMapper objectMapper) {
    this.tykClientService = tykClientService;
    this.tokenProvider = tokenProvider;
    this.objectMapper = objectMapper;
  }

  public List<NacImsiHistory> findImsiHistory(NacImsiHistoryRequest request) {
    try (Response response =
        tykClientService.post(
            ApiConstants.NAC_BACKEND_KEY,
            ApiConstants.NAC_IMSI_HISTORY_PATH,
            request,
            this::addAuthorization,
            this::mapBackendError)) {
      String responseBody = response.hasEntity() ? response.readEntity(String.class) : "";
      if (response.getStatus() < 200 || response.getStatus() >= 300) {
        throw mapBackendError(response.getStatus(), responseBody);
      }
      return parseAndValidateSuccess(responseBody);
    } catch (ProcessingException exception) {
      if (containsTimeout(exception)) {
        throw new BusinessException(
            ErrorCode.GATEWAY_TIMEOUT, ApiConstants.NAC_ERROR_TEXT_TIMEOUT, exception);
      }
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, ApiConstants.NAC_ERROR_TEXT_CONNECTION_FAILED, exception);
    }
  }

  private void addAuthorization(TykRequestHeaders headers) {
    headers.setAuthorization("Bearer " + tokenProvider.accessToken());
  }

  private List<NacImsiHistory> parseAndValidateSuccess(String responseBody) {
    if (responseBody == null || responseBody.isBlank()) {
      throw malformedResponse();
    }

    List<NacImsiHistory> histories;
    try {
      histories =
          objectMapper.readValue(
              responseBody, new TypeReference<List<NacImsiHistory>>() {});
    } catch (JsonProcessingException exception) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, ApiConstants.NAC_ERROR_TEXT_MALFORMED_SUCCESS, exception);
    }
    if (histories == null) {
      throw malformedResponse();
    }

    for (NacImsiHistory history : histories) {
      if (!isValidHistory(history)) {
        throw malformedResponse();
      }
    }
    return histories;
  }

  private static boolean isValidHistory(NacImsiHistory history) {
    if (history == null
        || history.imsi() == null
        || !history.imsi().matches(CommonConstants.IMSI_PATTERN)
        || history.imsi().length() > CommonConstants.IMSI_MAX_LENGTH
        || history.startDate() == null
        || history.endDate() == null) {
      return false;
    }
    try {
      return !LocalDate.parse(history.startDate()).isAfter(LocalDate.parse(history.endDate()));
    } catch (DateTimeParseException exception) {
      return false;
    }
  }

  private BusinessException mapBackendError(int status, String responseBody) {
    return switch (status) {
      case ApiConstants.NAC_HTTP_STATUS_BAD_REQUEST ->
          new BusinessException(
              ErrorCode.VALIDATION_ERROR, ApiConstants.NAC_ERROR_TEXT_INVALID_REQUEST);
      case ApiConstants.NAC_HTTP_STATUS_UNPROCESSABLE_ENTITY ->
          new BusinessException(ErrorCode.BUSINESS_ERROR, extractErrorText(responseBody));
      case ApiConstants.NAC_HTTP_STATUS_GATEWAY_TIMEOUT ->
          new BusinessException(
              ErrorCode.GATEWAY_TIMEOUT, ApiConstants.NAC_ERROR_TEXT_TIMEOUT);
      default ->
          new BusinessException(
              ErrorCode.INTERNAL_ERROR, ApiConstants.NAC_ERROR_TEXT_UNEXPECTED_RESPONSE);
    };
  }

  private String extractErrorText(String responseBody) {
    if (responseBody == null || responseBody.isBlank()) {
      return ApiConstants.NAC_ERROR_TEXT_BUSINESS_REJECTED;
    }
    try {
      JsonNode text = objectMapper.readTree(responseBody).path("error").path("text");
      if (text.isTextual() && !text.asText().isBlank()) {
        return text.asText();
      }
    } catch (JsonProcessingException ignored) {
      return ApiConstants.NAC_ERROR_TEXT_BUSINESS_REJECTED;
    }
    return ApiConstants.NAC_ERROR_TEXT_BUSINESS_REJECTED;
  }

  private static BusinessException malformedResponse() {
    return new BusinessException(
        ErrorCode.INTERNAL_ERROR, ApiConstants.NAC_ERROR_TEXT_MALFORMED_SUCCESS);
  }

  private static boolean containsTimeout(Throwable exception) {
    for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
      if (cause instanceof SocketTimeoutException || cause instanceof TimeoutException) {
        return true;
      }
    }
    return false;
  }

}
