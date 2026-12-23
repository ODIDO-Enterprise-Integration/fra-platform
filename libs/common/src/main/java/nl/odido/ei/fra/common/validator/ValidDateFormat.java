package nl.odido.ei.fra.common.validator;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Validates that the annotated String value, if present, is a valid date in yyyy-MM-dd format. */
@Documented
@Constraint(validatedBy = ValidDateFormatValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidDateFormat {

  String pattern() default "yyyy-MM-dd";

  String message() default "must be a valid date in yyyy-MM-dd format";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
