    package com.agritradeinsights.backend.dto;

    import jakarta.validation.constraints.Size;
    import lombok.Getter;
    import lombok.Setter;

    /**
     * DTO for updating the current user's profile information.
     * Allows partial updates. Password is not updated here.
     * Java fields use camelCase. Jackson handles snake_case JSON request body.
     */
    @Getter
    @Setter
    public class UserProfileUpdateDto {

        // Fields that the user can update via the profile page
        @Size(max = 50, message = "First name cannot exceed 50 characters")
        private String firstName; // Mapped from first_name

        @Size(max = 50, message = "Last name cannot exceed 50 characters")
        private String lastName; // Mapped from last_name

        @Size(max = 100, message = "Region cannot exceed 100 characters")
        private String region; // Mapped from region

        // Add other updatable fields from UserProfileData if needed
        // e.g., phoneNumber, organization, marketInterests, receiveUpdates
        // private String phoneNumber;
        // private String organization;
        // private String marketInterests;
        // private Boolean receiveUpdates;
    }
