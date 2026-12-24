package nl.odido.ei.fra.common.client.model;

import jakarta.ws.rs.HeaderParam;
import java.util.List;
import nl.odido.ei.headers.runtime.context.ExchangeContext;

public class TykRequestHeaders {

  @HeaderParam("Content-Type")
  private String contentType;

  @HeaderParam("Accept")
  private String accept;

  @HeaderParam("Accept-Charset")
  private String acceptCharset;

  @HeaderParam("Accept-Encoding")
  private String acceptEncoding;

  @HeaderParam("Connection")
  private String connection;

  @HeaderParam("Authorization")
  private String authorization;

  @HeaderParam("x-ibm-client-id")
  private String clientId;

  @HeaderParam("x-api-org-id")
  private String orgId;

  @HeaderParam("x-odido-upstream-url")
  private String upstreamUrl;

  @HeaderParam("X-Odido-Backend-Id")
  private String backendId;

  @HeaderParam("userID")
  private String functionalUserId;

  @HeaderParam("apikey")
  private String apiKey;

  @HeaderParam("x-tyk-authorization")
  private String tykAuthorization;

  @HeaderParam("Idempotency-Key")
  private String idempotencyKey;

  @HeaderParam("correlationid")
  private String plainCorrelationId;

  @HeaderParam("xapi-correlationid")
  private String correlationId;

  @HeaderParam("xapi-transactionid")
  private String transactionId;

  @HeaderParam("xapi-requestid")
  private String requestId;

  @HeaderParam("x-request-id")
  private String xRequestId;

  @HeaderParam("xapi-businesscomponent")
  private String businessComponent;

  @HeaderParam("xapi-orgtimestamp")
  private String orgTimestamp;

  @HeaderParam("xapi-timestamp")
  private String timestamp;

  @HeaderParam("xapi-userid")
  private String userId;

  @HeaderParam("xapi-servicename")
  private String serviceName;

  @HeaderParam("xAPI-searchKey")
  private List<String> searchKeys;

  @HeaderParam("xapi-priority")
  private String priority;

  public static TykRequestHeaders from(ExchangeContext context) {
    TykRequestHeaders headers = new TykRequestHeaders();
    headers.setCorrelationId(context.getCorrelationId());
    headers.setPlainCorrelationId(context.getCorrelationId());
    headers.setTransactionId(context.getTransactionId());
    headers.setRequestId(context.getRequestId());
    headers.setXRequestId(context.getRequestId());
    headers.setBusinessComponent(context.getBusinessComponent());
    headers.setTimestamp(context.getTimestamp());
    headers.setOrgTimestamp(context.getOrgTimestamp());
    headers.setUserId(context.getUserId());
    headers.setSearchKeys(context.getSearchKeys());
    return headers;
  }

  public String getContentType() { return contentType; }
  public void setContentType(String value) { contentType = value; }
  public String getAccept() { return accept; }
  public void setAccept(String value) { accept = value; }
  public String getAcceptCharset() { return acceptCharset; }
  public void setAcceptCharset(String value) { acceptCharset = value; }
  public String getAcceptEncoding() { return acceptEncoding; }
  public void setAcceptEncoding(String value) { acceptEncoding = value; }
  public String getConnection() { return connection; }
  public void setConnection(String value) { connection = value; }
  public String getAuthorization() { return authorization; }
  public void setAuthorization(String value) { authorization = value; }
  public String getClientId() { return clientId; }
  public void setClientId(String value) { clientId = value; }
  public String getOrgId() { return orgId; }
  public void setOrgId(String value) { orgId = value; }
  public String getUpstreamUrl() { return upstreamUrl; }
  public void setUpstreamUrl(String value) { upstreamUrl = value; }
  public String getBackendId() { return backendId; }
  public void setBackendId(String value) { backendId = value; }
  public String getFunctionalUserId() { return functionalUserId; }
  public void setFunctionalUserId(String value) { functionalUserId = value; }
  public String getApiKey() { return apiKey; }
  public void setApiKey(String value) { apiKey = value; }
  public String getTykAuthorization() { return tykAuthorization; }
  public void setTykAuthorization(String value) { tykAuthorization = value; }
  public String getIdempotencyKey() { return idempotencyKey; }
  public void setIdempotencyKey(String value) { idempotencyKey = value; }
  public String getPlainCorrelationId() { return plainCorrelationId; }
  public void setPlainCorrelationId(String value) { plainCorrelationId = value; }
  public String getCorrelationId() { return correlationId; }
  public void setCorrelationId(String value) { correlationId = value; }
  public String getTransactionId() { return transactionId; }
  public void setTransactionId(String value) { transactionId = value; }
  public String getRequestId() { return requestId; }
  public void setRequestId(String value) { requestId = value; }
  public String getXRequestId() { return xRequestId; }
  public void setXRequestId(String value) { xRequestId = value; }
  public String getBusinessComponent() { return businessComponent; }
  public void setBusinessComponent(String value) { businessComponent = value; }
  public String getOrgTimestamp() { return orgTimestamp; }
  public void setOrgTimestamp(String value) { orgTimestamp = value; }
  public String getTimestamp() { return timestamp; }
  public void setTimestamp(String value) { timestamp = value; }
  public String getUserId() { return userId; }
  public void setUserId(String value) { userId = value; }
  public String getServiceName() { return serviceName; }
  public void setServiceName(String value) { serviceName = value; }
  public List<String> getSearchKeys() { return searchKeys; }
  public void setSearchKeys(List<String> value) { searchKeys = value; }
  public String getPriority() { return priority; }
  public void setPriority(String value) { priority = value; }
}
