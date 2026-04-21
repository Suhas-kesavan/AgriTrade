package com.agritradeinsights.backend.dto.users;

import lombok.Getter;
import lombok.Setter;

/**
 * DTO to hold filter criteria for querying Users (Admin view).
 * Fields are camelCase, corresponding query parameters will be snake_case.
 */
@Getter
@Setter
public class UserFilterDto {
    private String role;     // Filter by role name (e.g., "ROLE_FARMER")
    private Boolean enabled; // Filter by enabled status (true or false)
    private String search;   // Search term for email, first name, or last name
}
