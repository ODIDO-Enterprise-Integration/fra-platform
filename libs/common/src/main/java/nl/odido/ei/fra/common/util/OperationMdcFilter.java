package nl.odido.ei.fra.common.util;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;
import nl.odido.ei.fra.common.constants.CommonConstants;
import org.jboss.logging.MDC;

/** Puts the operation name resolved from the request path in the MDC. */
@Provider
@Priority(Priorities.USER - 99) // after the headers extension's CorrelationIdFilter clears the MDC
public class OperationMdcFilter implements ContainerRequestFilter {

  @Override
  public void filter(ContainerRequestContext request) {
    String operation = OperationRegistry.resolve(request.getUriInfo().getPath());
    MDC.put(CommonConstants.LOG_OPERATION, operation != null ? operation : "");
  }
}
