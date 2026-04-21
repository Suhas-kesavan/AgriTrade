package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.ChangePasswordDto;
import com.agritradeinsights.backend.dto.MessageResponse; // Import if using for password change response
import com.agritradeinsights.backend.dto.UserProfileUpdateDto;
import com.agritradeinsights.backend.dto.users.UserDto;
import com.agritradeinsights.backend.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for managing the current user's profile and settings.
 */
@RestController
@RequestMapping("/api/users/me") // Base path for current user operations
@PreAuthorize("isAuthenticated()") // All endpoints require authentication
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @Autowired
    private UserService userService;

    /**
     * Gets the profile details of the currently authenticated user.
     * @return UserDto containing profile information.
     */
    @GetMapping
    public ResponseEntity<UserDto> getCurrentUserProfile() {
        log.info("Request received for current user profile");
        UserDto userProfile = userService.getCurrentUserProfile();
        // Jackson handles snake_case response
        return ResponseEntity.ok(userProfile);
    }

    /**
     * Updates the profile details of the currently authenticated user.
     * @param updateDto DTO containing fields to update (JSON expected in snake_case).
     * @return The updated UserDto.
     */
    @PutMapping
    public ResponseEntity<UserDto> updateCurrentUserProfile(
            @Valid @RequestBody UserProfileUpdateDto updateDto
    ) {
        log.info("Request received to update current user profile");
        UserDto updatedProfile = userService.updateCurrentUserProfile(updateDto);
        // Jackson handles snake_case response
        return ResponseEntity.ok(updatedProfile);
    }

    /**
     * Changes the password for the currently authenticated user.
     * @param changePasswordDto DTO containing current and new passwords (JSON expected in snake_case).
     * @return Success message or error response.
     */
    @PostMapping("/change-password")
    public ResponseEntity<MessageResponse> changeCurrentUserPassword(
            @Valid @RequestBody ChangePasswordDto changePasswordDto
    ) {
        log.info("Request received to change password for current user");
        // Service method handles verification and update. Throws exceptions on failure.
        userService.changeCurrentUserPassword(changePasswordDto);
        return ResponseEntity.ok(new MessageResponse("Password changed successfully."));
    }
}
