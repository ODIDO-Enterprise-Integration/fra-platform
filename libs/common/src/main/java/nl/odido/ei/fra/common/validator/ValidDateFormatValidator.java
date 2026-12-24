package nl.odido.ei.fra.common.validator;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Accepts null/blank (optional) or a strictly valid date in the configured pattern (default
 * yyyy-MM-dd). Single-digit month/day values such as 2026-7-06 are rejected.
 */
public class ValidDateFormatValidator implements ConstraintValidator<ValidDateFormat, String> {

  private DateTimeFormatter formatter;

  @Override
  public void initialize(ValidDateFormat annotation) {
    // "yyyy" must become "uuuu" for ResolverStyle.STRICT to resolve the year
    String strictPattern = annotation.pattern().replace("yyyy", "uuuu");
    this.formatter =
        DateTimeFormatter.ofPattern(strictPattern).withResolverStyle(ResolverStyle.STRICT);
  }

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null || value.isBlank()) {
      return true;
    }
    try {
      LocalDate.parse(value, formatter);
      return true;
    } catch (DateTimeParseException e) {
      return false;
    }
  }
}
