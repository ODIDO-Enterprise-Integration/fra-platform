package nl.odido.ei.fra.common.client;

import io.quarkus.rest.client.reactive.QuarkusRestClientBuilder;
import io.quarkus.tls.TlsConfiguration;
import io.quarkus.tls.TlsConfigurationRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.net.URI;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import nl.odido.ei.errors.runtime.api.BusinessException;
import nl.odido.ei.errors.runtime.api.ErrorCode;
import nl.odido.ei.fra.common.config.TykConfig;
import nl.odido.ei.logging.runtime.handler.Logger;

@ApplicationScoped
public class TykClientFactory {

  private final TykConfig config;
  private final Logger logger;
  private final TlsConfigurationRegistry tlsRegistry;
  private final ConcurrentHashMap<String, TykClient> clients = new ConcurrentHashMap<>();

  @Inject
  public TykClientFactory(
      TykConfig config, Logger logger, TlsConfigurationRegistry tlsRegistry) {
    this.config = config;
    this.logger = logger;
    this.tlsRegistry = tlsRegistry;
  }

  public TykClient getClient(String backendKey) {
    if (backendKey == null || backendKey.isBlank()) {
      throw new BusinessException(ErrorCode.INTERNAL_ERROR, "Backend key must not be blank");
    }
    String normalizedKey = backendKey.trim().toLowerCase(Locale.ROOT);
    return clients.computeIfAbsent(normalizedKey, this::buildClient);
  }

  public Set<String> getConfiguredBackends() {
    return config.backends().keySet();
  }

  private TykClient buildClient(String key) {
    TykConfig.BackendEntry entry = config.backends().get(key);
    if (entry == null) {
      throw new BusinessException(
          ErrorCode.INTERNAL_ERROR,
          "No backend configured for key '"
              + key
              + "'. Available backends: "
              + config.backends().keySet());
    }

    String tlsConfigurationName =
        entry.tlsConfigurationName().map(String::trim).filter(v -> !v.isEmpty()).orElse(null);
    logger.info(
        "Building Tyk REST client for backend '"
            + key
            + "' (connect="
            + entry.connectTimeout()
            + "ms, read="
            + entry.readTimeout()
            + "ms, tlsConfiguration="
            + (tlsConfigurationName == null ? "<default>" : tlsConfigurationName)
            + ")");

    QuarkusRestClientBuilder builder =
        QuarkusRestClientBuilder.newBuilder()
            .baseUri(URI.create(entry.url()))
            .connectTimeout(entry.connectTimeout(), TimeUnit.MILLISECONDS)
            .readTimeout(entry.readTimeout(), TimeUnit.MILLISECONDS);

    if (tlsConfigurationName != null) {
      TlsConfiguration tlsConfiguration =
          tlsRegistry
              .get(tlsConfigurationName)
              .orElseThrow(
                  () ->
                      new BusinessException(
                          ErrorCode.INTERNAL_ERROR,
                          "No TLS configuration named '"
                              + tlsConfigurationName
                              + "' is registered for backend '"
                              + key
                              + "'. Expected quarkus.tls."
                              + tlsConfigurationName
                              + ".* in application.properties."));
      builder.tlsConfiguration(tlsConfiguration);
    }

    return builder.build(TykClient.class);
  }
}
