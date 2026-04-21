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
 * DTO for representing a UserRequest in Admin views. Includes user details and admin notes.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserRequestDto {
    private Long id;
    private RequestType requestType;
    private String details;
    private Instant submittedDate;
    private RequestPriority priority; // Can be null
    private RequestStatus status;
    private String adminNotes; // Included for Admin

    // Submitting User Info
    private Long userId;
    private String userEmail;
    private String userFirstName; // Denormalized
    private String userLastName;  // Denormalized
}
