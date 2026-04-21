package com.agritradeinsights.backend.dto.users;

import com.agritradeinsights.backend.validation.PasswordConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

/**
 * DTO for Admin creating a new User.
 * Java fields use camelCase. Jackson handles snake_case JSON request body.
 */
@Getter
@Setter
public class UserCreateDto {

    @NotBlank(message = "Email cannot be blank")
    @Email(message = "Email should be valid")
    @Size(max = 100)
    private String email;

    @NotBlank(message = "Password cannot be blank")
    @Size(min = 8, max = 120, message = "Password must be between 8 and 120 characters")
    @PasswordConstraint
    private String password;

    @Size(max = 50)
    private String firstName; // Mapped from first_name

    @Size(max = 50)
    private String lastName; // Mapped from last_name

    // Default to true? Or require explicit setting by admin?
    private boolean enabled = true;

    @NotEmpty(message = "User must have at least one role")
    private Set<String> roles; // Set of role names (e.g., ["ROLE_FARMER", "ROLE_USER"])
}
