package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.RequestPriority;
import com.agritradeinsights.backend.entity.enums.RequestStatus;
import jakarta.validation.constraints.NotNull; // Status is likely required for updates
import lombok.Getter;
import lombok.Setter;

/**
 * DTO for Admin updating a UserRequest (Status, Priority, Notes).
 * Java fields use camelCase. Jackson handles snake_case JSON request body.
 */
@Getter
@Setter
public class AdminUserRequestUpdateDto {

    @NotNull(message = "Status cannot be null when updating")
    private RequestStatus status; // Admin sets the new status

    private RequestPriority priority; // Admin can set/update priority

    private String adminNotes; // Admin adds/updates notes
}
