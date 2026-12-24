package nl.odido.ei.fra.common.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.concurrent.TimeoutException;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.common.client.model.TykRequestHeaders;
import nl.odido.ei.fra.common.config.TykConfig;
import nl.odido.ei.headers.runtime.context.ExchangeContext;
import nl.odido.ei.logging.runtime.config.LoggingConfig;
import nl.odido.ei.logging.runtime.handler.LogContext;
import nl.odido.ei.logging.runtime.handler.Logger;
import nl.odido.ei.logging.runtime.masking.MaskService;
import org.eclipse.microprofile.faulttolerance.exceptions.FaultToleranceException;

@ApplicationScoped
public class TykClientService {

  private static final String LOG_FIELD_EVENT = "event";
  private static final String LOG_EVENT_OUTBOUND = "OUTBOUND";
  private static final String LOG_EVENT_INBOUND = "INBOUND";
  private static final String HEADER_X_TYK_TRACE_ID = "X-Tyk-Trace-Id";
  private static final String HEADER_GATEWAY_GENERATOR = "x-generator";
  private static final String SENSITIVE_BODY_PLACEHOLDER = "<sensitive response body masked>";
  private static final Set<String> TIMEOUT_EXCEPTION_CLASS_NAMES =
      Set.of(
          "io.netty.channel.ConnectTimeoutException",
          "io.vertx.core.impl.NoStackTraceTimeoutException");

  private final ExchangeContext requestContext;
  private final Logger logger;
  private final Instance<LoggingConfig> loggingConfigInstance;
  private final Instance<ObjectMapper> objectMapperInstance;
  private final TykClientFactory tykClientFactory;
  private final TykConfig config;
  private final TykResilientInvoker resilientInvoker;

  @Inject
  public TykClientService(
      ExchangeContext requestContext,
      Logger logger,
      Instance<LoggingConfig> loggingConfigInstance,
      Instance<ObjectMapper> objectMapperInstance,
      TykClientFactory tykClientFactory,
      TykConfig config,
      TykResilientInvoker resilientInvoker) {
    this.requestContext = requestContext;
    this.logger = logger;
    this.loggingConfigInstance = loggingConfigInstance;
    this.objectMapperInstance = objectMapperInstance;
    this.tykClientFactory = tykClientFactory;
    this.config = config;
    this.resilientInvoker = resilientInvoker;
  }

  public Response get(String backendKey, String path) {
    return sendRequest(resolveClient(backendKey), "GET", path, null, backendKey, null, null);
  }

  public Response get(
      String backendKey, String path, Consumer<TykRequestHeaders> headerCustomizer) {
    return sendRequest(
        resolveClient(backendKey), "GET", path, null, backendKey, headerCustomizer, null);
  }

  public Response post(String backendKey, String path, Object body) {
    return sendRequest(resolveClient(backendKey), "POST", path, body, backendKey, null, null);
  }

  public Response post(
      String backendKey, String path, Object body, Consumer<TykRequestHeaders> headerCustomizer) {
    return sendRequest(
        resolveClient(backendKey), "POST", path, body, backendKey, headerCustomizer, null);
  }

  public Response post(
      String backendKey,
      String path,
      Object body,
      Consumer<TykRequestHeaders> headerCustomizer,
      BiFunction<Integer, String, BusinessException> errorMapper) {
    return sendRequest(
        resolveClient(backendKey), "POST", path, body, backendKey, headerCustomizer, errorMapper);
  }

  public Response put(String backendKey, String path, Object body) {
    return sendRequest(resolveClient(backendKey), "PUT", path, body, backendKey, null, null);
  }

  public Response patch(String backendKey, String path, Object body) {
    return sendRequest(resolveClient(backendKey), "PATCH", path, body, backendKey, null, null);
  }

  public Response delete(String backendKey, String path) {
    return sendRequest(resolveClient(backendKey), "DELETE", path, null, backendKey, null, null);
  }

  private Response sendRequest(
      TykClient client,
      String method,
      String path,
      Object body,
      String backendKey,
      Consumer<TykRequestHeaders> headerCustomizer,
      BiFunction<Integer, String, BusinessException> errorMapper) {
    validateRequest(client, method, path);
    LoggingConfig loggingConfig =
        loggingConfigInstance.isResolvable() ? loggingConfigInstance.get() : null;
    String backendName = backendKey == null ? client.getClass().getSimpleName() : backendKey;
    String maskedRequestPayload = maskBody(body, loggingConfig);

    var outboundLog =
        LogContext.builder()
            .field(LOG_FIELD_EVENT, LOG_EVENT_OUTBOUND)
            .field("backendName", backendName)
            .field("httpMethod", method)
            .field("endpointPath", path);
    if (maskedRequestPayload != null && isResponseBodyLoggingEnabled(loggingConfig)) {
      outboundLog.field("requestPayload", maskedRequestPayload);
    }
    logger.info("Sending request to Tyk backend", outboundLog.build());

    long startTime = System.currentTimeMillis();
    try {
      TykRequestHeaders headers = buildHeaders(backendKey, headerCustomizer);
      Response response =
          invokeWithResilience(method, () -> executeCall(client, method, path, headers, body));
      return handleResponse(
          response,
          backendName,
          method,
          path,
          startTime,
          loggingConfig,
          isResponseBodyLoggingSuppressed(backendKey),
          errorMapper);
    } catch (BusinessException exception) {
      throw exception;
    } catch (WebApplicationException exception) {
      handleWebApplicationException(
          exception,
          backendName,
          path,
          startTime,
          loggingConfig,
          isResponseBodyLoggingSuppressed(backendKey),
          errorMapper);
      throw exception;
    } catch (ProcessingException exception) {
      handleProcessingException(exception, backendName, path, startTime);
      throw exception;
    } catch (FaultToleranceException exception) {
      handleResilienceFailure(exception, backendName, path, startTime);
      throw exception;
    }
  }

  private Response handleResponse(
      Response response,
      String backendName,
      String method,
      String path,
      long startTime,
      LoggingConfig loggingConfig,
      boolean suppressResponseBodyLog,
      BiFunction<Integer, String, BusinessException> errorMapper) {
    long durationMs = System.currentTimeMillis() - startTime;
    int status = response.getStatus();
    boolean responseLoggingEnabled = isResponseBodyLoggingEnabled(loggingConfig);
    boolean logResponseBody = responseLoggingEnabled && !suppressResponseBodyLog;
    boolean bodyNeeded = logResponseBody || status >= 400;
    String responseBody = bodyNeeded ? extractResponseBody(response) : null;
    String maskedResponseBody =
        maskedResponseBodyForLog(
            responseBody, responseLoggingEnabled, suppressResponseBodyLog, loggingConfig);

    var inboundLog =
        LogContext.builder()
            .field(LOG_FIELD_EVENT, LOG_EVENT_INBOUND)
            .field("backendName", backendName)
            .field("httpMethod", method)
            .field("endpointPath", path)
            .field("statusCode", status)
            .field("durationMs", durationMs);
    if (maskedResponseBody != null) {
      inboundLog.field("responseBody", maskedResponseBody);
    }
    int contentLength = response.getLength();
    if (contentLength >= 0) {
      inboundLog.field("responseSize", contentLength);
    } else if (responseBody != null) {
      inboundLog.field("responseSize", responseBody.length());
    }
    String tykTraceId = response.getHeaderString(HEADER_X_TYK_TRACE_ID);
    if (tykTraceId != null && !tykTraceId.isBlank()) {
      inboundLog.field("tykTraceId", tykTraceId);
    }
    logger.info("Received response from Tyk backend", inboundLog.build());

    if (status >= 400) {
      String safeResponseBody =
          !responseLoggingEnabled || suppressResponseBodyLog
              ? SENSITIVE_BODY_PLACEHOLDER
              : MaskService.maskWithConfig(responseBody, loggingConfig);
      logger.error(
          "Tyk backend returned HTTP " + status + " (" + backendName + ")",
          LogContext.builder()
              .field(LOG_FIELD_EVENT, LOG_EVENT_INBOUND)
              .field("backendName", backendName)
              .field("endpointPath", path)
              .field("statusCode", status)
              .field("responseBody", safeResponseBody)
              .build(),
          null);
      response.close();
      throw mapError(status, responseBody, errorMapper);
    }
    return response;
  }

  private void handleWebApplicationException(
      WebApplicationException exception,
      String backendName,
      String path,
      long startTime,
      LoggingConfig loggingConfig,
      boolean suppressResponseBodyLog,
      BiFunction<Integer, String, BusinessException> errorMapper) {
    Response response = exception.getResponse();
    if (response == null) {
      logger.error(
          "Tyk backend invocation failed (" + backendName + ")",
          LogContext.builder()
              .field(LOG_FIELD_EVENT, LOG_EVENT_INBOUND)
              .field("backendName", backendName)
              .field("endpointPath", path)
              .field("durationMs", System.currentTimeMillis() - startTime)
              .build(),
          exception);
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, backendName + " invocation failed", exception);
    }
    int status = response.getStatus();
    String responseBody = extractResponseBody(response);
    String maskedResponseBody =
        !isResponseBodyLoggingEnabled(loggingConfig) || suppressResponseBodyLog
            ? SENSITIVE_BODY_PLACEHOLDER
            : responseBody == null
                ? "no body"
                : MaskService.maskWithConfig(responseBody, loggingConfig);
    String traceId = response.getHeaderString(HEADER_X_TYK_TRACE_ID);
    String gateway = response.getHeaderString(HEADER_GATEWAY_GENERATOR);
    logger.error(
        "Tyk backend invocation failed with HTTP " + status + " (" + backendName + ")",
        LogContext.builder()
            .field(LOG_FIELD_EVENT, LOG_EVENT_INBOUND)
            .field("backendName", backendName)
            .field("endpointPath", path)
            .field("statusCode", status)
            .field("durationMs", System.currentTimeMillis() - startTime)
            .field("responseBody", maskedResponseBody)
            .field("gatewayTraceId", traceId == null ? "n/a" : traceId)
            .field("gateway", gateway == null ? "n/a" : gateway)
            .build(),
        exception);
    if (status == 401 || status == 403) {
      logger.error(
          "Tyk rejected backend '"
              + backendName
              + "' with HTTP "
              + status
              + "; verify the configured OAuth credentials and gateway access policy."
              + " Gateway trace id="
              + (traceId == null ? "<none returned>" : traceId));
    }
    response.close();
    throw mapError(status, responseBody, errorMapper);
  }

  private void handleProcessingException(
      ProcessingException exception, String backendName, String path, long startTime) {
    long durationMs = System.currentTimeMillis() - startTime;
    if (isTimeout(exception)) {
      logger.error(
          "Tyk backend invocation timed out (" + backendName + ")",
          LogContext.builder()
              .field(LOG_FIELD_EVENT, LOG_EVENT_INBOUND)
              .field("backendName", backendName)
              .field("endpointPath", path)
              .field("durationMs", durationMs)
              .build(),
          exception);
      throw new BusinessException(
          ErrorCode.GATEWAY_TIMEOUT, backendName + " request timed out", exception);
    }
    logger.error(
        "Tyk backend connection failed (" + backendName + ")",
        LogContext.builder()
            .field(LOG_FIELD_EVENT, LOG_EVENT_INBOUND)
            .field("backendName", backendName)
            .field("endpointPath", path)
            .field("durationMs", durationMs)
            .build(),
        exception);
    throw new BusinessException(
        ErrorCode.INTERNAL_ERROR, backendName + " connection failed", exception);
  }

  private void handleResilienceFailure(
      FaultToleranceException exception, String backendName, String path, long startTime) {
    logger.error(
        "Tyk backend call stopped by resilience policy (" + backendName + ")",
        LogContext.builder()
            .field(LOG_FIELD_EVENT, LOG_EVENT_INBOUND)
            .field("backendName", backendName)
            .field("endpointPath", path)
            .field("durationMs", System.currentTimeMillis() - startTime)
            .build(),
        exception);
    throw new BusinessException(
        ErrorCode.GATEWAY_TIMEOUT, ErrorCode.GATEWAY_TIMEOUT.message(), exception);
  }

  private Response invokeWithResilience(String method, Supplier<Response> call) {
    return "GET".equals(method)
        ? resilientInvoker.callIdempotent(call)
        : resilientInvoker.callMutating(call);
  }

  private Response executeCall(
      TykClient client, String method, String path, TykRequestHeaders headers, Object body) {
    return switch (method) {
      case "GET" -> client.get(path, headers);
      case "POST" -> client.post(path, headers, body);
      case "PUT" -> client.put(path, headers, body);
      case "PATCH" -> client.patch(path, headers, body);
      case "DELETE" -> client.delete(path, headers);
      default -> throw new IllegalArgumentException("Unsupported HTTP method: " + method);
    };
  }

  private TykRequestHeaders buildHeaders(
      String backendKey, Consumer<TykRequestHeaders> headerCustomizer) {
    TykRequestHeaders headers = TykRequestHeaders.from(requestContext);
    TykConfig.BackendEntry entry = backendConfig(backendKey);
    if (entry != null) {
      entry.serviceName().ifPresent(headers::setServiceName);
      entry.upstreamUrl().ifPresent(headers::setUpstreamUrl);
      entry.clientId().ifPresent(headers::setClientId);
      entry.orgId().ifPresent(headers::setOrgId);
      entry.contentType().ifPresent(headers::setContentType);
      entry.accept().ifPresent(headers::setAccept);
      entry.acceptCharset().ifPresent(headers::setAcceptCharset);
      entry.acceptEncoding().ifPresent(headers::setAcceptEncoding);
      entry.connection().ifPresent(headers::setConnection);
      applyGatewayCredential(headers, entry);
    }
    if (headerCustomizer != null) {
      headerCustomizer.accept(headers);
    }
    return headers;
  }

  private void applyGatewayCredential(
      TykRequestHeaders headers, TykConfig.BackendEntry entry) {
    String apiKey = entry.apiKey().map(String::trim).filter(v -> !v.isEmpty()).orElse(null);
    if (apiKey == null) {
      return;
    }
    String headerName = entry.apiKeyHeader().trim();
    switch (headerName.toLowerCase(Locale.ROOT)) {
      case "authorization" -> headers.setAuthorization(apiKey);
      case "apikey" -> headers.setApiKey(apiKey);
      case "x-tyk-authorization" -> headers.setTykAuthorization(apiKey);
      default ->
          throw new BusinessException(
              ErrorCode.INTERNAL_ERROR,
              "Unsupported api-key-header '"
                  + headerName
                  + "'. Supported values: Authorization, apikey, x-tyk-authorization.");
    }
  }

  private void validateRequest(TykClient client, String method, String path) {
    if (client == null) {
      throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Tyk client is not configured");
    }
    if (method == null || method.isBlank()) {
      throw new BusinessException(ErrorCode.INTERNAL_ERROR, "HTTP method is not specified");
    }
    if (path == null || path.isBlank()) {
      throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Backend endpoint path is missing");
    }
    if (path.startsWith("/")
        || path.contains("//")
        || path.contains("..")
        || path.contains("\\")
        || containsControlOrWhitespace(path)) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR,
          "Backend path must be a constant relative path without traversal or whitespace");
    }
  }

  private static boolean containsControlOrWhitespace(String value) {
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      if (character <= 0x20 || character == 0x7F) {
        return true;
      }
    }
    return false;
  }

  private TykClient resolveClient(String backendKey) {
    return tykClientFactory.getClient(backendKey);
  }

  private TykConfig.BackendEntry backendConfig(String backendKey) {
    if (backendKey == null) {
      return null;
    }
    return config.backends().get(backendKey.trim().toLowerCase(Locale.ROOT));
  }

  private BusinessException mapError(
      int status,
      String responseBody,
      BiFunction<Integer, String, BusinessException> errorMapper) {
    if (errorMapper != null) {
      return errorMapper.apply(status, responseBody);
    }
    ErrorCode errorCode =
        switch (status) {
          case 502, 503, 504 -> ErrorCode.GATEWAY_TIMEOUT;
          default -> status >= 400 && status < 500
              ? ErrorCode.BUSINESS_ERROR
              : ErrorCode.INTERNAL_ERROR;
        };
    return new BusinessException(
        errorCode,
        responseBody == null || responseBody.isBlank() ? errorCode.message() : responseBody);
  }

  private String maskBody(Object body, LoggingConfig loggingConfig) {
    if (body == null || !isResponseBodyLoggingEnabled(loggingConfig)) {
      return null;
    }
    String payload;
    if (body instanceof CharSequence) {
      payload = body.toString();
    } else if (!objectMapperInstance.isResolvable()) {
      return "<body-not-serialized>";
    } else {
      try {
        payload = objectMapperInstance.get().writeValueAsString(body);
      } catch (JsonProcessingException exception) {
        logger.debug("Failed to serialize request body for masking: " + exception.getMessage());
        return "<serialization-error>";
      }
    }
    return MaskService.maskWithConfig(payload, loggingConfig);
  }

  private String extractResponseBody(Response response) {
    if (response == null || !response.hasEntity()) {
      return null;
    }
    response.bufferEntity();
    MediaType mediaType = response.getMediaType();
    if (!isTextualMediaType(mediaType)) {
      return "<non-text body (" + mediaType + ") not logged>";
    }
    try {
      return response.readEntity(String.class);
    } catch (ProcessingException exception) {
      logger.debug("Failed to read Tyk response body: " + exception.getMessage());
      return "<response-read-error>";
    }
  }

  private static boolean isResponseBodyLoggingEnabled(LoggingConfig loggingConfig) {
    return loggingConfig != null && loggingConfig.enabled() && loggingConfig.requestResponseLogging();
  }

  public static String maskedResponseBodyForLog(
      String responseBody,
      boolean responseLoggingEnabled,
      boolean suppressResponseBodyLog,
      LoggingConfig loggingConfig) {
    if (!responseLoggingEnabled) {
      return null;
    }
    if (suppressResponseBodyLog) {
      return SENSITIVE_BODY_PLACEHOLDER;
    }
    return responseBody == null ? null : MaskService.maskWithConfig(responseBody, loggingConfig);
  }

  private boolean isResponseBodyLoggingSuppressed(String backendKey) {
    TykConfig.BackendEntry entry = backendConfig(backendKey);
    return entry != null && !entry.logResponseBody();
  }

  private static boolean isTextualMediaType(MediaType mediaType) {
    if (mediaType == null) {
      return true;
    }
    String type = mediaType.getType() == null ? "" : mediaType.getType().toLowerCase(Locale.ROOT);
    String subtype =
        mediaType.getSubtype() == null ? "" : mediaType.getSubtype().toLowerCase(Locale.ROOT);
    if ("text".equals(type)) {
      return true;
    }
    return "application".equals(type)
        && (subtype.equals("json")
            || subtype.equals("xml")
            || subtype.equals("xhtml+xml")
            || subtype.equals("x-www-form-urlencoded")
            || subtype.endsWith("+json")
            || subtype.endsWith("+xml"));
  }

  private static boolean isTimeout(Throwable exception) {
    for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
      if (cause instanceof TimeoutException
          || cause instanceof SocketTimeoutException
          || cause instanceof HttpTimeoutException
          || TIMEOUT_EXCEPTION_CLASS_NAMES.contains(cause.getClass().getName())) {
        return true;
      }
    }
    return false;
  }
}
