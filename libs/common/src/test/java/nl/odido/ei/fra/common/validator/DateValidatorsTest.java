package nl.odido.ei.fra.common.validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class DateValidatorsTest {

  @Test
  void validDateFormatAcceptsStrictDatesAndBlank() {
    ValidDateFormat annotation = Mockito.mock(ValidDateFormat.class);
    Mockito.when(annotation.pattern()).thenReturn("yyyy-MM-dd");
    ValidDateFormatValidator validator = new ValidDateFormatValidator();
    validator.initialize(annotation);

    assertTrue(validator.isValid("2026-07-06", null));
    assertTrue(validator.isValid(null, null));
    assertTrue(validator.isValid(" ", null));
    assertFalse(validator.isValid("2026-7-06", null));
    assertFalse(validator.isValid("2026-02-30", null));
  }

  @Test
  void isoOffsetDateTimeRequiresOffset() {
    IsoOffsetDateTimeValidator validator = new IsoOffsetDateTimeValidator();

    assertTrue(validator.isValid("2026-12-09T10:15:30+01:00", null));
    assertTrue(validator.isValid("2026-12-09T10:15:30Z", null));
    assertTrue(validator.isValid(null, null));
    assertFalse(validator.isValid("2026-12-09T10:15:30", null));
    assertFalse(validator.isValid("not-a-timestamp", null));
  }
}
