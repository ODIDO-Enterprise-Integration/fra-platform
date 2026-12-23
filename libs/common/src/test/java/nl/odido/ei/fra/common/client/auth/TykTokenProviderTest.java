package nl.odido.ei.fra.common.client.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import nl.odido.ei.errors.runtime.api.BusinessException;
import org.junit.jupiter.api.Test;

class TykTokenProviderTest {

  @Test
  void accessTokenAcquiresAndCachesClientCredentialsToken() {
    TykTokenClient client = mock(TykTokenClient.class);
    when(client.acquireToken("client_credentials", "client", "secret", "fra.read"))
        .thenReturn(new TykTokenResponse("access-token", 3600, "Bearer"));
    TykTokenProvider provider = new TykTokenProvider(client, "client", "secret", "fra.read", 30);

    assertEquals("access-token", provider.accessToken());
    assertEquals("access-token", provider.accessToken());

    verify(client).acquireToken("client_credentials", "client", "secret", "fra.read");
  }

  @Test
  void accessTokenFailsExplicitlyWhenCredentialsAreMissing() {
    TykTokenClient client = mock(TykTokenClient.class);
    TykTokenProvider provider = new TykTokenProvider(client, "", "", "", 30);

    assertThrows(BusinessException.class, provider::accessToken);
  }

}
