package com.agritradeinsights.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/**
 * DTO for initiating a password reset request.
 * Expects snake_case JSON key 'email'.
 */
@Getter
@Setter
public class PasswordResetRequestDto {

    @NotBlank(message = "Email cannot be blank")
    @Email(message = "Please provide a valid email address")
    private String email;
}
