package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.RequestPriority;
import com.agritradeinsights.backend.entity.enums.RequestStatus;
import com.agritradeinsights.backend.entity.enums.RequestType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * DTO for representing a UserRequest to the submitting user.
 * Excludes admin notes and user details (implicit).
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserRequestDto {
    private Long id;
    private RequestType requestType; // mapped to request_type
    private String details;
    private Instant submittedDate; // mapped to submitted_date
    private RequestPriority priority; // Can be null
    private RequestStatus status;
    // Admin notes are usually excluded from the user view
}
