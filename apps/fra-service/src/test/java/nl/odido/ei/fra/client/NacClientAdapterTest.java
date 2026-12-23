package nl.odido.ei.fra.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.ws.rs.core.Response;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.List;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.common.client.TykClientService;
import nl.odido.ei.fra.common.client.model.TykRequestHeaders;
import nl.odido.ei.fra.common.client.auth.TykTokenProvider;
import nl.odido.ei.fra.client.model.request.NacImsiHistoryRequest;
import org.junit.jupiter.api.Test;

class NacClientAdapterTest {

  @Test
  void acceptsEmptyArrayFromNac() {
    NacClientAdapter adapter = adapterReturning(200, "[]");

    assertEquals(List.of(), adapter.findImsiHistory(request()));
  }

  @Test
  void mapsNacBusinessErrorToBusinessFailure() {
    NacClientAdapter adapter =
        adapterReturning(422, "{\"error\":{\"code\":22,\"text\":\"NAC rejected\"}}");

    BusinessException exception =
        assertThrows(BusinessException.class, () -> adapter.findImsiHistory(request()));

    assertEquals(ErrorCode.BUSINESS_ERROR, exception.getErrorCode());
  }

  @Test
  void rejectsMalformedNacSuccessPayload() {
    NacClientAdapter adapter = adapterReturning(200, "{}");

    BusinessException exception =
        assertThrows(BusinessException.class, () -> adapter.findImsiHistory(request()));

    assertEquals(ErrorCode.INTERNAL_ERROR, exception.getErrorCode());
  }

  @Test
  void addsOAuthBearerAuthorizationToTykRequest() {
    TykClientService tykClientService = mock(TykClientService.class);
    TykTokenProvider tokenProvider = mock(TykTokenProvider.class);
    when(tokenProvider.accessToken()).thenReturn("access-token");
    when(tykClientService.post(anyString(), anyString(), any(), any(), any()))
        .thenAnswer(
            invocation -> {
              Consumer<TykRequestHeaders> headerCustomizer = invocation.getArgument(3);
              TykRequestHeaders headers = new TykRequestHeaders();
              headerCustomizer.accept(headers);
              assertEquals("Bearer access-token", headers.getAuthorization());
              return Response.ok("[]").build();
            });
    NacClientAdapter adapter =
        new NacClientAdapter(tykClientService, tokenProvider, new ObjectMapper());

    assertEquals(List.of(), adapter.findImsiHistory(request()));
  }

  private static NacClientAdapter adapterReturning(int status, String body) {
    TykClientService tykClientService = mock(TykClientService.class);
    TykTokenProvider tokenProvider = mock(TykTokenProvider.class);
    when(tokenProvider.accessToken()).thenReturn("access-token");
    when(tykClientService.post(anyString(), anyString(), any(), any(), any()))
        .thenAnswer(
            invocation -> {
              if (status >= 400) {
                BiFunction<Integer, String, BusinessException> errorMapper =
                    invocation.getArgument(4);
                throw errorMapper.apply(status, body);
              }
              return Response.status(status).entity(body).build();
            });
    return new NacClientAdapter(tykClientService, tokenProvider, new ObjectMapper());
  }

  private static NacImsiHistoryRequest request() {
    return new NacImsiHistoryRequest("+31612345678", "2026-01-01", "2026-06-30");
  }

}
