package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.*; // Import necessary DTOs
import com.agritradeinsights.backend.dto.users.UserCreateDto;
import com.agritradeinsights.backend.dto.users.UserDto;
import com.agritradeinsights.backend.dto.users.UserFilterDto;
import com.agritradeinsights.backend.dto.users.UserUpdateDto;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Service interface for managing User entities, including profile operations.
 */
public interface UserService {

    // --- Admin Operations (Existing) ---
    Page<UserDto> findAllFiltered(UserFilterDto filter, Pageable pageable);
    Optional<UserDto> findById(Long id); // Renamed from findByIdAdmin for clarity
    UserDto createUser(UserCreateDto createDto);
    UserDto updateUser(Long id, UserUpdateDto updateDto); // Admin update
    void deleteUser(Long id);

    // --- NEW: Current User Profile Operations ---

    /**
     * Retrieves the profile DTO for the currently authenticated user.
     * @return UserDto containing the current user's details.
     * @throws ResourceNotFoundException if the authenticated user cannot be found.
     */
    UserDto getCurrentUserProfile();

    /**
     * Updates the profile information for the currently authenticated user.
     * @param updateDto DTO containing the fields to update.
     * @return The updated UserDto.
     */
    UserDto updateCurrentUserProfile(UserProfileUpdateDto updateDto);

    /**
     * Changes the password for the currently authenticated user.
     * Verifies the current password before setting the new one.
     * @param changePasswordDto DTO containing current and new passwords.
     */
    void changeCurrentUserPassword(ChangePasswordDto changePasswordDto);

}
