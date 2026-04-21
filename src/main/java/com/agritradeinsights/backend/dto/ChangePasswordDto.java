    package com.agritradeinsights.backend.dto;

    import com.agritradeinsights.backend.validation.PasswordConstraint; // Import custom validation
    import jakarta.validation.constraints.NotBlank;
    // Import Size if using it alongside PasswordConstraint
    // import jakarta.validation.constraints.Size;
    import lombok.Getter;
    import lombok.Setter;

    /**
     * DTO for the user changing their own password.
     * Java fields use camelCase. Jackson handles snake_case JSON request body.
     */
    @Getter
    @Setter
    public class ChangePasswordDto {

        @NotBlank(message = "Current password cannot be blank")
        private String currentPassword; // Mapped from current_password

        @NotBlank(message = "New password cannot be blank")
        // Apply custom password complexity validation
        @PasswordConstraint
        // Optional: Keep Size if PasswordConstraint doesn't enforce length strictly
        // @Size(min = 8, max = 120, message = "Password must be between 8 and 120 characters")
        private String newPassword; // Mapped from new_password

        // No need for confirm_password here, backend only needs the new one once validated
        // Frontend should handle the confirmation match before sending
    }
