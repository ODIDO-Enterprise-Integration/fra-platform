package nl.odido.ei.fra.common.client.auth;

import static nl.odido.ei.fra.common.constants.CommonConstants.TYK_GRANT_TYPE_CLIENT_CREDENTIALS;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import java.time.Instant;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;

@ApplicationScoped
public class TykTokenProvider {

  private final TykTokenClient tokenClient;
  private final String clientId;
  private final String clientSecret;
  private final String scope;
  private final long refreshBeforeExpirySeconds;
  private String accessToken;
  private Instant refreshAt = Instant.EPOCH;

  @Inject
  public TykTokenProvider(
      @RestClient TykTokenClient tokenClient,
      @ConfigProperty(name = "fra.nac.auth.client-id", defaultValue = "") String clientId,
      @ConfigProperty(name = "fra.nac.auth.client-secret", defaultValue = "") String clientSecret,
      @ConfigProperty(name = "fra.nac.auth.scope", defaultValue = "") String scope,
      @ConfigProperty(name = "fra.nac.auth.refresh-before-expiry-seconds", defaultValue = "30")
          long refreshBeforeExpirySeconds) {
    this.tokenClient = tokenClient;
    this.clientId = clientId;
    this.clientSecret = clientSecret;
    this.scope = scope;
    this.refreshBeforeExpirySeconds = Math.max(0, refreshBeforeExpirySeconds);
  }

  public synchronized String accessToken() {
    if (accessToken != null && Instant.now().isBefore(refreshAt)) {
      return accessToken;
    }
    if (clientId.isBlank() || clientSecret.isBlank() || scope.isBlank()) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, "Tyk client credentials and scope are not configured");
    }

    TykTokenResponse response;
    try {
      response =
          tokenClient.acquireToken(
              TYK_GRANT_TYPE_CLIENT_CREDENTIALS, clientId, clientSecret, scope);
    } catch (ProcessingException | WebApplicationException exception) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, "Unable to acquire the Tyk access token", exception);
    }

    if (response == null
        || response.accessToken() == null
        || response.accessToken().isBlank()
        || response.expiresInSeconds() <= 0) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR, "Tyk returned an invalid access token response");
    }

    accessToken = response.accessToken();
    long cacheSeconds =
        Math.max(0, response.expiresInSeconds() - refreshBeforeExpirySeconds);
    refreshAt = Instant.now().plusSeconds(cacheSeconds);
    return accessToken;
  }
}
