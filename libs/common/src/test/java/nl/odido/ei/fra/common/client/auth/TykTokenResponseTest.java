package nl.odido.ei.fra.common.client.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class TykTokenResponseTest {

  @Test
  void deserializesTokenResponseWithAdditionalFields() throws Exception {
    String responseBody =
        """
        {
          "access_token": "access-token",
          "expires_in": 300,
          "refresh_expires_in": 0,
          "token_type": "Bearer",
          "not-before-policy": 0,
          "scope": "scope-nac-service"
        }
        """;

    TykTokenResponse response =
        new ObjectMapper().readValue(responseBody, TykTokenResponse.class);

    assertEquals("access-token", response.accessToken());
    assertEquals(300, response.expiresInSeconds());
    assertEquals("Bearer", response.tokenType());
  }
}
