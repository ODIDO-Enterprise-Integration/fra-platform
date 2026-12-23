package nl.odido.ei.fra.common.config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import io.smallrye.config.WithName;
import nl.odido.ei.fra.common.constants.CommonConstants;

@ConfigMapping(prefix = "fra.db")
public interface FraDbConfig {

  @WithName("function")
  @WithDefault(CommonConstants.FRA_DB_FUNCTION)
  String dbFunction();

  @WithName("function-timeout-seconds")
  @WithDefault(CommonConstants.FRA_DB_FUNCTION_TIMEOUT_SECONDS_DEFAULT)
  int dbFunctionTimeoutSeconds();
}
