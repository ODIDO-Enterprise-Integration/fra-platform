package nl.odido.ei.fra.v1.dto.request;

import static nl.odido.ei.fra.common.constants.CommonConstants.*;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import nl.odido.ei.fra.common.validator.ValidDateFormat;

@ChronologicalDateRange
public record FraUsageAndLocationsRequest(
    @NotBlank @Pattern(regexp = "^B.*$") String caseId,
    @NotBlank @Size(max = MSISDN_MAX_LENGTH) @Pattern(regexp = MSISDN_PATTERN) String msisdn,
    @NotBlank @Size(max = CUSTOMER_CODE_MAX_LENGTH) @Pattern(regexp = CUSTOMER_CODE_PATTERN)
        String customerCode,
    @NotBlank @ValidDateFormat String startDate,
    @NotBlank @ValidDateFormat String endDate) {}
