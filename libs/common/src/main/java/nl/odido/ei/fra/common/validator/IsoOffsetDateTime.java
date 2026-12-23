package nl.odido.ei.fra.common.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Validates that the annotated String value, if present, is an ISO-8601 offset date-time. */
@Documented
@Constraint(validatedBy = IsoOffsetDateTimeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface IsoOffsetDateTime {

  String message() default
      "must be a valid ISO-8601 offset timestamp (example: 2026-12-09T10:15:30+01:00)";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
