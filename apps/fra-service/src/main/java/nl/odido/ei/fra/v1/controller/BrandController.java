package nl.odido.ei.fra.v1.controller;

import static nl.odido.ei.fra.common.constants.CommonConstants.API_BASE_PATH;
import static nl.odido.ei.fra.common.constants.CommonConstants.API_MULTIBRAND_USAGE_AND_LOCATIONS_PATH;
import static nl.odido.ei.fra.common.constants.CommonConstants.HEADER_CHANNEL;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import nl.odido.ei.fra.v1.dto.request.FraRequestHeaders;
import nl.odido.ei.fra.v1.dto.response.FraUsageAndLocationsResponse;
import nl.odido.ei.fra.v1.dto.request.FraUsageAndLocationsRequest;
import nl.odido.ei.fra.v1.service.FraUsageAndLocationsService;
import nl.odido.ei.headers.runtime.context.ExchangeContext;
import nl.odido.ei.logging.runtime.handler.Logger;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path(API_BASE_PATH + API_MULTIBRAND_USAGE_AND_LOCATIONS_PATH)
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@Tag(
    name = "FRA - Usage and locations",
    description = "Gather usage and location data for a contract")
public class BrandController {

  private final Logger logger;
  private final ExchangeContext exchangeContext;
  private final FraUsageAndLocationsService service;

  public BrandController(
      Logger logger, ExchangeContext exchangeContext, FraUsageAndLocationsService service) {
    this.logger = logger;
    this.exchangeContext = exchangeContext;
    this.service = service;
  }

  @POST
  @Operation(
      operationId = "gatherUsageAndLocations",
      summary = "Gather usage and location data",
      description =
          "Validates the request, resolves the IMSI history through NAC and submits the request to"
              + " FRA. The xAPI headers are validated by the platform headers extension.")
  @APIResponse(
      responseCode = "204",
      description = "FRA accepted the request",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_JSON,
              schema = @Schema(implementation = FraUsageAndLocationsResponse.class)))
  public Response gather(
      @HeaderParam(HEADER_CHANNEL)
          @Parameter(description = "Originating channel; forwarded to FRA only")
          String channel,
      @Valid @NotNull(message = "request body is required") FraUsageAndLocationsRequest request) {

    logger.debug("Processing usage and locations request");

    service.gather(request, toHeaders(channel));

    logger.debug("Usage and locations request completed");

    return Response.status(Response.Status.NO_CONTENT)
        .type(MediaType.APPLICATION_JSON)
        .entity(new FraUsageAndLocationsResponse())
        .build();
  }

  private FraRequestHeaders toHeaders(String channel) {
    return new FraRequestHeaders(
        exchangeContext.getCorrelationId(),
        exchangeContext.getRequestId(),
        exchangeContext.getTransactionId(),
        exchangeContext.getTimestamp(),
        exchangeContext.getOrgTimestamp(),
        exchangeContext.getBusinessComponent(),
        exchangeContext.getUserId(),
        channel,
        exchangeContext.getServiceProvider(),
        exchangeContext.getSearchKeys());
  }
}
