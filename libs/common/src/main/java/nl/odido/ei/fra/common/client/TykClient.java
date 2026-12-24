package nl.odido.ei.fra.common.client;

import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.Encoded;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import nl.odido.ei.fra.common.client.model.TykRequestHeaders;

@Path("/")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public interface TykClient {

  @GET
  @Path("{path:.+}")
  Response get(@Encoded @PathParam("path") String path, @BeanParam TykRequestHeaders headers);

  @POST
  @Path("{path:.+}")
  Response post(
      @Encoded @PathParam("path") String path, @BeanParam TykRequestHeaders headers, Object body);

  @PUT
  @Path("{path:.+}")
  Response put(
      @Encoded @PathParam("path") String path, @BeanParam TykRequestHeaders headers, Object body);

  @PATCH
  @Path("{path:.+}")
  Response patch(
      @Encoded @PathParam("path") String path, @BeanParam TykRequestHeaders headers, Object body);

  @DELETE
  @Path("{path:.+}")
  Response delete(@Encoded @PathParam("path") String path, @BeanParam TykRequestHeaders headers);
}
