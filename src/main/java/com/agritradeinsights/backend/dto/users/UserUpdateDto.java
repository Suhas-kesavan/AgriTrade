package com.agritradeinsights.backend.dto.users;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

/**
 * DTO for Admin updating an existing User. Allows partial updates.
 * Password is NOT updated via this DTO.
 * Java fields use camelCase. Jackson handles snake_case JSON request body.
 */
@Getter
@Setter
public class UserUpdateDto {

    @Size(max = 50)
    private String firstName; // Mapped from first_name

    @Size(max = 50)
    private String lastName; // Mapped from last_name

    // Use Boolean object type to distinguish between not provided (null) and explicitly set to false
    private Boolean enabled;

    @NotEmpty(message = "User must have at least one role") // Ensure roles aren't accidentally removed completely
    private Set<String> roles; // Full set of roles the user should have after update
}
