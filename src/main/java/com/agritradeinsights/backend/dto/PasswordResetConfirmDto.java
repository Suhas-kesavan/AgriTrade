package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.validation.PasswordConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * DTO for confirming a password reset using a token and new password.
 * Expects snake_case JSON keys 'token' and 'new_password'.
 */
@Getter
@Setter
public class PasswordResetConfirmDto {

    @NotBlank(message = "Token cannot be blank")
    private String token;

    @NotBlank(message = "New password cannot be blank")
    @Size(min = 8, max = 120, message = "Password must be between 8 and 120 characters")
    @PasswordConstraint
    private String newPassword; // Mapped from new_password
}
