package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.UserRequestCreateDto;
import com.agritradeinsights.backend.dto.UserRequestDto;
import com.agritradeinsights.backend.service.UserRequestService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for authenticated users to manage their User Requests.
 */
@RestController
@RequestMapping("/api/user-requests") // Base path
@PreAuthorize("isAuthenticated()") // All endpoints require authentication
public class UserRequestController {

    private static final Logger log = LoggerFactory.getLogger(UserRequestController.class);

    @Autowired
    private UserRequestService userRequestService;

    /**
     * Creates a new request for the current user.
     * @param createDto DTO with request details (JSON expected in snake_case).
     * @return The created UserRequestDto (JSON returned in snake_case).
     */
    @PostMapping
    public ResponseEntity<UserRequestDto> submitRequest(
        @Valid @RequestBody UserRequestCreateDto createDto
    ) {
        log.info("Request received to create user request: type={}", createDto.getRequestType());
        UserRequestDto createdRequest = userRequestService.createRequest(createDto);
        return new ResponseEntity<>(createdRequest, HttpStatus.CREATED);
    }

    /**
     * Gets the current user's submitted requests, paginated.
     * @param pageable Pagination/sorting info (e.g., ?page=0&size=10&sort=submitted_date,desc).
     * @return Page of UserRequestDto.
     */
    @GetMapping("/mine")
    public ResponseEntity<Page<UserRequestDto>> getMyRequests(
        @PageableDefault(size = 10, sort = "submittedDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("Request received for current user's requests: pageable={}", pageable);
        Page<UserRequestDto> requestPage = userRequestService.findRequestsForCurrentUser(pageable);
        return ResponseEntity.ok(requestPage);
    }

    /**
     * Gets a specific request by ID, ensuring it belongs to the current user.
     * @param id The ID of the UserRequest.
     * @return The UserRequestDto or 404 Not Found.
     */
    @GetMapping("/mine/{id}")
    public ResponseEntity<UserRequestDto> getMyRequestById(@PathVariable Long id) {
        log.info("Request received for user's own request ID: {}", id);
        return userRequestService.findRequestByIdForCurrentUser(id)
                                 .map(ResponseEntity::ok)
                                 .orElse(ResponseEntity.notFound().build());
    }
}
