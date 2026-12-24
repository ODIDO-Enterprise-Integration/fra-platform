package nl.odido.ei.fra.common.constants;

import java.time.format.DateTimeFormatter;

public final class CommonConstants {

  private CommonConstants() {}

  public static final String API_MULTIBRAND_USAGE_AND_LOCATIONS_PATH =
      "/brands/usage-and-locations";
  public static final String API_BASE_PATH = "/fra/api/v1";

  public static final String TYK_GRANT_TYPE_CLIENT_CREDENTIALS = "client_credentials";

  public static final String HEADER_CORRELATION_ID = "xAPI-correlationID";
  public static final String HEADER_REQUEST_ID = "xAPI-requestID";
  public static final String HEADER_TIMESTAMP = "xAPI-timestamp";
  public static final String HEADER_ORG_TIMESTAMP = "xAPI-orgTimestamp";
  public static final String HEADER_BUSINESS_COMPONENT = "xAPI-businessComponent";
  public static final String HEADER_TRANSACTION_ID = "xAPI-transactionID";
  public static final String HEADER_USER_ID = "xAPI-userID";
  public static final String HEADER_SEARCH_KEY = "xAPI-searchKey";
  public static final String HEADER_CHANNEL = "xAPI-channel";
  public static final String HEADER_SERVICE_PROVIDER = "xAPI-serviceProvider";

  public static final int HEADER_ID_MAX_LENGTH = 32;
  public static final int MSISDN_MAX_LENGTH = 20;
  public static final String MSISDN_PATTERN = "^\\+\\d{1,19}$";
  public static final int CUSTOMER_CODE_MAX_LENGTH = 24;
  public static final String CUSTOMER_CODE_PATTERN = "^[0-9.]+$";
  public static final String CASE_ID_PREFIX = "B";
  public static final int IMSI_MAX_LENGTH = 20;
  public static final String IMSI_PATTERN = "^\\d{1,19}$";
  public static final String ISO_DATE_PATTERN = "^\\d{4}-\\d{2}-\\d{2}$";
  public static final String ISO_OFFSET_DATE_TIME_PATTERN = ".+T.+(Z|[+\\-].+)";

  public static final String FRA_DB_FUNCTION =
      "BENLFR01.PKG_XML_INTERFACE.F_RECEIVE_MESSAGE";
  public static final String FRA_DB_FUNCTION_TIMEOUT_SECONDS_DEFAULT = "180";
  public static final String FRA_DB_REQUEST_PARAMETER = "PIC_XML";

  public static final String XML_ELEMENT_CASE_ID = "caseID";
  public static final String XML_ELEMENT_IMSI_LIST = "IMSIList";
  public static final String XML_ELEMENT_IMSI = "IMSI";
  public static final String XML_ELEMENT_START_DATE = "startDate";
  public static final String XML_ELEMENT_END_DATE = "endDate";
  public static final String XML_ELEMENT_RESULT_CODE = "resultCode";
  public static final String XML_ELEMENT_RESULT_TEXT = "resultText";
  public static final int FRA_SUCCESS_RESULT_CODE = 0;

  public static final int API_ERROR_CODE_VALIDATION = 22;
  public static final int API_ERROR_CODE_FRA_BUSINESS_FAILURE = 22;
  public static final int API_ERROR_CODE_TIMEOUT = 10;
  public static final int API_ERROR_CODE_TECHNICAL = 32;

  public static final String OPERATION_MULTIBRAND_USAGE_AND_LOCATION_DATA_GATHER =
      "MultibrandUsageandlocationdataGather_1";

  public static final DateTimeFormatter BACKEND_TIMESTAMP_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");

  public static final String LOG_OPERATION = "operation";
  public static final String LOG_FIELD_EVENT = "event";
  public static final String LOG_EVENT_BEGIN = "BEGIN";
  public static final String LOG_EVENT_END = "END";
  public static final String LOG_EVENT_OUTBOUND = "OUTBOUND";
  public static final String LOG_EVENT_INBOUND = "INBOUND";
}
