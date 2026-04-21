package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.AdminUserRequestDto;
import com.agritradeinsights.backend.dto.AdminUserRequestUpdateDto;
import com.agritradeinsights.backend.dto.UserRequestFilterDto; // Import Filter DTO
import com.agritradeinsights.backend.entity.enums.RequestStatus; // Import Enums for RequestParam
import com.agritradeinsights.backend.entity.enums.RequestType;
import com.agritradeinsights.backend.service.UserRequestService;
import com.google.common.base.CaseFormat; // Import Guava CaseFormat
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat; // Import DateTimeFormat
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate; // Import LocalDate
import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for Admin operations on UserRequest entities.
 * Includes manual mapping for snake_case sort parameters and filtering.
 */
@RestController
@RequestMapping("/api/admin/user-requests")
@PreAuthorize("hasRole('ADMIN')") // Secure all endpoints for Admin
public class AdminUserRequestController {

    private static final Logger log = LoggerFactory.getLogger(AdminUserRequestController.class);

    @Autowired
    private UserRequestService userRequestService;

    /**
     * Gets a paginated and filtered list of all user requests. Admin only.
     * Supports pagination, sorting (maps snake_case sort params), and filtering.
     * Example: GET /api/admin/user-requests?page=0&size=15&sort=submitted_date,desc&status=PENDING&request_type=SUPPORT
     *
     * @param status Optional filter by RequestStatus enum.
     * @param requestType Optional filter by RequestType enum.
     * @param userId Optional filter by the submitting user's ID.
     * @param userEmail Optional filter by the submitting user's email (case-insensitive).
     * @param submittedAfter Optional filter for requests submitted on or after this date (YYYY-MM-DD).
     * @param submittedBefore Optional filter for requests submitted on or before this date (YYYY-MM-DD).
     * @param pageable Pagination and sorting information (e.g., ?page=0&size=10&sort=submitted_date,desc).
     * @return A Page of AdminUserRequestDto matching the criteria.
     */
    @GetMapping
    public ResponseEntity<Page<AdminUserRequestDto>> getAllUserRequests(
            // --- Filter Request Parameters ---
            @RequestParam(name = "status", required = false) RequestStatus status,
            @RequestParam(name = "request_type", required = false) RequestType requestType,
            @RequestParam(name = "user_id", required = false) Long userId,
            @RequestParam(name = "user_email", required = false) String userEmail,
            @RequestParam(name = "user_region", required = false) String userRegion, // <<< ADDED parameter
            @RequestParam(name = "submitted_after", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate submittedAfter,
            @RequestParam(name = "submitted_before", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate submittedBefore,
            // --- End Filter Parameters ---
            @PageableDefault(size = 20, sort = "submittedDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("Admin/Officer request: Get user requests (Raw Pageable): {}, Filters: [Status={}, Type={}, UserID={}, UserEmail={}, Region={}, After={}, Before={}]",
                pageable, status, requestType, userId, userEmail, userRegion, submittedAfter, submittedBefore); // Updated log

        // --- Create Filter DTO ---
        UserRequestFilterDto filter = new UserRequestFilterDto();
        filter.setStatus(status);
        filter.setRequestType(requestType);
        filter.setUserId(userId);
        filter.setUserEmail(userEmail);
        filter.setUserRegion(userRegion); // <<< SET parameter
        filter.setSubmittedAfter(submittedAfter);
        filter.setSubmittedBefore(submittedBefore);
        // --- End Create Filter DTO ---

        // --- Map Sort Properties ---
        Pageable mappedPageable = mapSortPropertiesToCamelCase(pageable);
        log.info("Mapped Pageable for Service: {}", mappedPageable);
        // --- End Mapping ---

        Page<AdminUserRequestDto> requestPage = userRequestService.findAllRequestsAdmin(filter, mappedPageable);
        return ResponseEntity.ok(requestPage);
    }

    /**
     * Gets a single user request by ID. Admin only.
     * @param id The ID of the UserRequest.
     * @return The AdminUserRequestDto or 404 Not Found.
     */
    @GetMapping("/{id}")
    public ResponseEntity<AdminUserRequestDto> getUserRequestById(@PathVariable Long id) {
        log.info("Admin request: Get user request by ID - {}", id);
        return userRequestService.findRequestByIdAdmin(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Updates the status, priority, or admin notes of a user request. Admin only.
     * @param id The ID of the UserRequest to update.
     * @param updateDto DTO containing the fields to update (JSON expected in snake_case).
     * @return The updated AdminUserRequestDto (JSON returned in snake_case).
     */
    @PutMapping("/{id}")
    public ResponseEntity<AdminUserRequestDto> updateUserRequest(
            @PathVariable Long id,
            @Valid @RequestBody AdminUserRequestUpdateDto updateDto
    ) {
        log.info("Admin request: Update user request - ID={}", id);
        AdminUserRequestDto updatedRequest = userRequestService.updateRequestAdmin(id, updateDto);
        return ResponseEntity.ok(updatedRequest);
    }


    // --- Helper Method for Sort Mapping (Conditional Conversion) ---
    private Pageable mapSortPropertiesToCamelCase(Pageable pageable) {
        Sort originalSort = pageable.getSort();
        if (originalSort.isUnsorted()) {
            return pageable; // No sorting requested
        }

        List<Sort.Order> mappedOrders = originalSort.stream()
                .map(order -> {
                    String property = order.getProperty();
                    String mappedProperty = property; // Default to original

                    // Only convert if the property contains an underscore (likely snake_case)
                    if (property.contains("_")) {
                        try {
                            // Convert snake_case to camelCase
                            mappedProperty = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, property);
                            log.trace("Mapping sort property '{}' to '{}'", property, mappedProperty);
                        } catch (Exception e) {
                            log.warn("Could not convert sort property '{}' from snake_case to camelCase: {}", property, e.getMessage());
                            mappedProperty = property; // Fallback to original on error
                        }
                    } else {
                        // Assume property is already camelCase (e.g., from @PageableDefault)
                        log.trace("Sort property '{}' assumed to be camelCase, no mapping applied.", property);
                    }
                    // Return new Order object with potentially mapped property name
                    return order.isAscending() ? Sort.Order.asc(mappedProperty) : Sort.Order.desc(mappedProperty);
                })
                .collect(Collectors.toList());

        Sort mappedSort = Sort.by(mappedOrders);

        // Create new PageRequest with original page/size but mapped sort
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), mappedSort);
    }



}
