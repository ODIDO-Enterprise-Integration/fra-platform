package nl.odido.ei.fra.v1.dto.response;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Map;

/** Empty JSON object returned after FRA successfully accepts the request. */
public record FraUsageAndLocationsResponse() {

  @JsonValue
  public Map<String, Object> toJsonObject() {
    return Map.of();
  }
}
