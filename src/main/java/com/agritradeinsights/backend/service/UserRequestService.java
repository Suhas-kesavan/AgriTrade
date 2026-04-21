package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.*; // Import Admin DTOs & Filter DTO
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Service interface for managing User Requests (User submission and Admin management).
 */
public interface UserRequestService {

    // --- User Operations ---
    UserRequestDto createRequest(UserRequestCreateDto createDto);
    Page<UserRequestDto> findRequestsForCurrentUser(Pageable pageable);
    Optional<UserRequestDto> findRequestByIdForCurrentUser(Long id);

    // --- Admin Operations ---

    /**
     * Finds all user requests based on filter criteria, paginated. Admin only.
     * @param filter DTO containing filter criteria (status, type, user, dates).
     * @param pageable Pagination and sorting information.
     * @return A Page of AdminUserRequestDto.
     */
    Page<AdminUserRequestDto> findAllRequestsAdmin(UserRequestFilterDto filter, Pageable pageable); // Updated signature

    /**
     * Finds any user request by its ID. Admin only.
     * @param id The ID of the UserRequest.
     * @return Optional containing AdminUserRequestDto if found.
     */
    Optional<AdminUserRequestDto> findRequestByIdAdmin(Long id);

    /**
     * Updates the status, priority, and/or admin notes for a user request. Admin only.
     * @param id The ID of the UserRequest to update.
     * @param updateDto DTO containing the fields to update.
     * @return The updated AdminUserRequestDto.
     */
    AdminUserRequestDto updateRequestAdmin(Long id, AdminUserRequestUpdateDto updateDto);

}
