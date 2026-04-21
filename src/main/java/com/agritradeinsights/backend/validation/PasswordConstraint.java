package com.agritradeinsights.backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * Custom validation constraint annotation for password complexity.
 * Checks for minimum length, uppercase, lowercase, digit, and special character.
 */
@Documented
@Constraint(validatedBy = PasswordConstraintValidator.class) // Link to the validator implementation
@Target({ ElementType.METHOD, ElementType.FIELD, ElementType.ANNOTATION_TYPE, ElementType.PARAMETER }) // Where this annotation can be applied
@Retention(RetentionPolicy.RUNTIME) // Needs to be available at runtime for validation framework
public @interface PasswordConstraint {

    // Default error message if validation fails
    String message() default "Password does not meet complexity requirements (must include uppercase, lowercase, digit, special character, and be 8-120 characters long)";

    // Standard constraint annotation elements
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
