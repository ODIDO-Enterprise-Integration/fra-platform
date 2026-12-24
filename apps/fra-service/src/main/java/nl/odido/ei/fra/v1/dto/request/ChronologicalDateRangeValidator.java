package nl.odido.ei.fra.v1.dto.request;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class ChronologicalDateRangeValidator
    implements ConstraintValidator<ChronologicalDateRange, FraUsageAndLocationsRequest> {

  @Override
  public boolean isValid(
      FraUsageAndLocationsRequest request, ConstraintValidatorContext context) {
    if (request == null
        || request.startDate() == null
        || request.startDate().isBlank()
        || request.endDate() == null
        || request.endDate().isBlank()) {
      return true;
    }

    try {
      boolean validRange =
          !LocalDate.parse(request.startDate()).isAfter(LocalDate.parse(request.endDate()));
      if (!validRange) {
        context.disableDefaultConstraintViolation();
        context
            .buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
            .addPropertyNode("endDate")
            .addConstraintViolation();
      }
      return validRange;
    } catch (DateTimeParseException exception) {
      return true;
    }
  }
}
