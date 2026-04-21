package com.agritradeinsights.backend.dto.users;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant; // Import Instant
import java.util.Set;

/**
 * DTO for representing User details, potentially for Admin views.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private Long id;
    private String email;
    private String firstName; // Mapped to first_name
    private String lastName;  // Mapped to last_name
    private boolean enabled; // User status
    private Set<String> roles; // Role names as Strings
    private Instant createdAt; // Mapped to created_at
    private Instant updatedAt; // Mapped to updated_at
}
