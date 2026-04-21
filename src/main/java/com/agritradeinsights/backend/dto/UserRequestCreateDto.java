package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.RequestPriority;
import com.agritradeinsights.backend.entity.enums.RequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * DTO for creating a new UserRequest.
 * Java fields use camelCase. Jackson handles snake_case JSON request body.
 */
@Getter
@Setter
public class UserRequestCreateDto {

    @NotNull(message = "Request type cannot be null")
    private RequestType requestType; // mapped from request_type

    @NotBlank(message = "Request details cannot be blank")
    @Size(min = 10, max = 5000, message = "Details must be between 10 and 5000 characters") // Example size
    private String details;

    // Priority might be optional for user submission
    private RequestPriority priority;
}
