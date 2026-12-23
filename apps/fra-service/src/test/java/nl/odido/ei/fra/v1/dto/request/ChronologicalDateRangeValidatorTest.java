package nl.odido.ei.fra.v1.dto.request;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.Test;

class ChronologicalDateRangeValidatorTest {

  private final ChronologicalDateRangeValidator validator =
      new ChronologicalDateRangeValidator();

  @Test
  void acceptsSameDayAndChronologicalRanges() {
    assertTrue(validator.isValid(request("2026-01-01", "2026-01-01"), null));
    assertTrue(validator.isValid(request("2026-01-01", "2026-06-30"), null));
  }

  @Test
  void rejectsReversedRangeAndReportsEndDate() {
    ConstraintValidatorContext context = mock(ConstraintValidatorContext.class, RETURNS_DEEP_STUBS);
    when(context.getDefaultConstraintMessageTemplate()).thenReturn("range");

    assertFalse(validator.isValid(request("2026-06-30", "2026-01-01"), context));

    verify(context.buildConstraintViolationWithTemplate("range")).addPropertyNode("endDate");
  }

  @Test
  void leavesDateFormatValidationToFieldConstraints() {
    assertTrue(validator.isValid(request("not-a-date", "2026-01-01"), null));
    assertTrue(validator.isValid(request(null, "2026-01-01"), null));
  }

  private static FraUsageAndLocationsRequest request(String startDate, String endDate) {
    return new FraUsageAndLocationsRequest(
        "B123", "+31612345678", "12345", startDate, endDate);
  }
}
