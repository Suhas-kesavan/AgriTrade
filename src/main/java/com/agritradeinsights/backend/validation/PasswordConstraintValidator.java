package com.agritradeinsights.backend.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.regex.Pattern; // Can use regex or simple checks

public class PasswordConstraintValidator implements ConstraintValidator<PasswordConstraint, String> {

    // You can use Regex (more concise) or individual checks (potentially clearer)

    // --- Option 1: Using Regex ---
    // Example Regex: (?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\S+$).{8,120}
    // Explanation:
    // (?=.*[0-9])   - Positive lookahead for at least one digit
    // (?=.*[a-z])   - Positive lookahead for at least one lowercase letter
    // (?=.*[A-Z])   - Positive lookahead for at least one uppercase letter
    // (?=.*[@#$%^&+=!]) - Positive lookahead for at least one special character (customize set)
    // (?=\S+$)      - Positive lookahead for no whitespace allowed
    // .{8,120}      - Matches 8 to 120 characters
    // private static final Pattern PASSWORD_PATTERN =
    //     Pattern.compile("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,120}$");

    // --- Option 2: Using Character Checks (Example Implementation) ---
    private static final String SPECIAL_CHARS = "@#$%^&+=!";

    @Override
    public void initialize(PasswordConstraint constraintAnnotation) {
        // Initialization logic if needed (e.g., read parameters from annotation)
    }

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            // Consider null values invalid, or handle based on @NotBlank/@NotNull presence elsewhere
            // Returning true here means only non-null values are checked by *this* validator
            return true;
        }

        // Check Length (redundant if @Size is also used, but good practice)
        if (password.length() < 8 || password.length() > 120) {
            // You can customize the message using context.buildConstraintViolationWithTemplate
             context.disableDefaultConstraintViolation();
             context.buildConstraintViolationWithTemplate("Password length must be between 8 and 120 characters.").addConstraintViolation();
            return false;
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;
        boolean hasWhitespace = false;

        for (char ch : password.toCharArray()) {
            if (Character.isUpperCase(ch)) hasUpper = true;
            else if (Character.isLowerCase(ch)) hasLower = true;
            else if (Character.isDigit(ch)) hasDigit = true;
            else if (SPECIAL_CHARS.indexOf(ch) >= 0) hasSpecial = true;
            else if (Character.isWhitespace(ch)) hasWhitespace = true;
        }

        if (hasWhitespace) {
             // Optional: Customize message for specific failure
             context.disableDefaultConstraintViolation();
             context.buildConstraintViolationWithTemplate("Password cannot contain whitespace.").addConstraintViolation();
             return false;
        }

        // Return true only if all conditions are met
        return hasUpper && hasLower && hasDigit && hasSpecial;
    }
}
