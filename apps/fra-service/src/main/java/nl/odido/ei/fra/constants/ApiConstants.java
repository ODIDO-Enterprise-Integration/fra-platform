package nl.odido.ei.fra.constants;

public final class ApiConstants {

  private ApiConstants() {}

  public static final String NAC_BACKEND_KEY = "nac";
  public static final String NAC_IMSI_HISTORY_PATH = "nac/api/v1/imsi-histories/msisdns";

  public static final int NAC_HTTP_STATUS_BAD_REQUEST = 400;
  public static final int NAC_HTTP_STATUS_UNPROCESSABLE_ENTITY = 422;
  public static final int NAC_HTTP_STATUS_GATEWAY_TIMEOUT = 504;

  public static final String NAC_ERROR_TEXT_TIMEOUT = "Timeout awaiting NAC response";
  public static final String NAC_ERROR_TEXT_CONNECTION_FAILED = "NAC service connection failed";
  public static final String NAC_ERROR_TEXT_MALFORMED_SUCCESS =
      "NAC returned a malformed success response";
  public static final String NAC_ERROR_TEXT_INVALID_REQUEST =
      "One or more request fields are invalid";
  public static final String NAC_ERROR_TEXT_UNEXPECTED_RESPONSE =
      "NAC service returned an unexpected response";
  public static final String NAC_ERROR_TEXT_BUSINESS_REJECTED =
      "NAC rejected the business request";
}
