package nl.odido.ei.fra.common.client;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.time.temporal.ChronoUnit;
import java.util.function.Supplier;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.faulttolerance.exceptions.TimeoutException;

@ApplicationScoped
public class TykResilientInvoker {

  @Timeout(value = 35, unit = ChronoUnit.SECONDS)
  @Retry(
      maxRetries = 2,
      delay = 200,
      delayUnit = ChronoUnit.MILLIS,
      jitter = 100,
      jitterDelayUnit = ChronoUnit.MILLIS,
      retryOn = {ProcessingException.class, TimeoutException.class},
      abortOn = {WebApplicationException.class})
  @CircuitBreaker(
      requestVolumeThreshold = 10,
      delay = 10,
      delayUnit = ChronoUnit.SECONDS,
      successThreshold = 2,
      failOn = {ProcessingException.class, TimeoutException.class})
  public Response callIdempotent(Supplier<Response> call) {
    return call.get();
  }

  @Timeout(value = 35, unit = ChronoUnit.SECONDS)
  @CircuitBreaker(
      requestVolumeThreshold = 10,
      delay = 10,
      delayUnit = ChronoUnit.SECONDS,
      successThreshold = 2,
      failOn = {ProcessingException.class, TimeoutException.class})
  public Response callMutating(Supplier<Response> call) {
    return call.get();
  }
}
