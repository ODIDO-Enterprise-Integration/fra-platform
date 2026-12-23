package nl.odido.ei.fra.v1.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import jakarta.ws.rs.core.Response;
import java.util.List;
import nl.odido.ei.fra.v1.dto.request.FraRequestHeaders;
import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;
import nl.odido.ei.fra.v1.service.FraUsageAndLocationsService;
import nl.odido.ei.headers.runtime.context.ExchangeContext;
import nl.odido.ei.logging.runtime.handler.Logger;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class BrandControllerTest {

  @Test
  void returnsEmptyJsonObjectAndPassesPlatformHeadersToService() {
    ExchangeContext context = new ExchangeContext();
    context.setCorrelationId("correlation");
    context.setRequestId("request");
    context.setTransactionId("transaction");
    context.setTimestamp("2026-12-09T10:15:30+01:00");
    context.setOrgTimestamp("2026-12-09T10:15:29+01:00");
    context.setBusinessComponent("SUGAR");
    context.setUserId("user");
    context.setServiceProvider("TMNL");
    context.setSearchKeys(List.of("ACC-123"));
    FraUsageAndLocationsService service = mock(FraUsageAndLocationsService.class);
    BrandController controller = new BrandController(mock(Logger.class), context, service);
    FraUsageAndLocationsRequest request =
        new FraUsageAndLocationsRequest(
            "B123", "+31612345678", "12345", "2026-01-01", "2026-06-30");

    Response response = controller.gather("WEB", request);

    assertEquals(204, response.getStatus());
    assertEquals(java.util.Map.of(), ((nl.odido.ei.fra.v1.dto.response.FraUsageAndLocationsResponse) response.getEntity()).toJsonObject());
    ArgumentCaptor<FraRequestHeaders> headers = ArgumentCaptor.forClass(FraRequestHeaders.class);
    verify(service).gather(any(FraUsageAndLocationsRequest.class), headers.capture());
    assertEquals("transaction", headers.getValue().transactionId());
    assertEquals("WEB", headers.getValue().channel());
    assertEquals("TMNL", headers.getValue().serviceProvider());
    assertEquals(List.of("ACC-123"), headers.getValue().searchKeys());
  }
}
