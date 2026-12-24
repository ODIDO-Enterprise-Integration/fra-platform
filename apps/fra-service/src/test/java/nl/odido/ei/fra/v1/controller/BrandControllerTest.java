package nl.odido.ei.fra.v1.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import jakarta.ws.rs.core.Response;
import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;
import nl.odido.ei.fra.v1.service.FraUsageAndLocationsService;
import nl.odido.ei.logging.runtime.handler.Logger;
import org.junit.jupiter.api.Test;

class BrandControllerTest {

  @Test
  void returnsNoContentAndPassesChannelToService() {
    FraUsageAndLocationsService service = mock(FraUsageAndLocationsService.class);
    BrandController controller = new BrandController(mock(Logger.class), service);
    FraUsageAndLocationsRequest request =
        new FraUsageAndLocationsRequest(
            "B123", "+31612345678", "12345", "2026-01-01", "2026-06-30");

    Response response = controller.gather("WEB", request);

    assertEquals(204, response.getStatus());
    assertEquals(java.util.Map.of(), ((nl.odido.ei.fra.v1.dto.response.FraUsageAndLocationsResponse) response.getEntity()).toJsonObject());
    verify(service).gather(request, "WEB");
  }
}
