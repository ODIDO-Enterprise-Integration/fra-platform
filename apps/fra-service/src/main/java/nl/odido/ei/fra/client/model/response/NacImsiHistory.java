package nl.odido.ei.fra.client.model.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// fail-on-unknown-properties is enabled service-wide; NAC may add response fields.
@JsonIgnoreProperties(ignoreUnknown = true)
public record NacImsiHistory(String imsi, String startDate, String endDate) {}
