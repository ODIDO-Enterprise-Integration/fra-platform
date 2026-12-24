package nl.odido.ei.fra.common.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import java.util.Map;
import java.util.Optional;

@ConfigMapping(prefix = "tyk")
public interface TykConfig {

  Map<String, BackendEntry> backends();

  interface BackendEntry {

    String url();

    @WithDefault("5000")
    int connectTimeout();

    @WithDefault("30000")
    int readTimeout();

    @WithDefault("true")
    boolean logResponseBody();

    Optional<String> tlsConfigurationName();

    Optional<String> serviceName();

    Optional<String> upstreamUrl();

    Optional<String> clientId();

    Optional<String> orgId();

    Optional<String> apiKey();

    @WithDefault("Authorization")
    String apiKeyHeader();

    Optional<String> contentType();

    Optional<String> accept();

    Optional<String> acceptCharset();

    Optional<String> acceptEncoding();

    Optional<String> connection();
  }
}
