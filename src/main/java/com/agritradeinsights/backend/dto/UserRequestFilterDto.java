package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.RequestStatus;
import com.agritradeinsights.backend.entity.enums.RequestType;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * DTO to hold filter criteria for querying User Requests (Admin view).
 * Fields are camelCase, corresponding query parameters will be snake_case.
 */
@Getter
@Setter
public class UserRequestFilterDto {

    private RequestStatus status; // filter by status
    private RequestType requestType; // filter by request_type
    private Long userId; // filter by user_id
    private String userEmail; // filter by user email (alternative to ID)

    // --- NEW FIELD ---
    private String userRegion; // filter by user_region

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate submittedAfter; // filter by submitted_after (inclusive)

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate submittedBefore; // filter by submitted_before (inclusive)

    // Add search term for details if needed later
    // private String search;
}
