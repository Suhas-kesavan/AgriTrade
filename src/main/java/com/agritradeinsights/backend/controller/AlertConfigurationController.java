package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.AlertConfigurationCreateUpdateDto;
import com.agritradeinsights.backend.dto.AlertConfigurationDto;
import com.agritradeinsights.backend.service.AlertConfigurationService;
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
 * REST Controller for authenticated users to manage their Alert Configurations.
 */
@RestController
@RequestMapping("/api/alert-configurations") // Base path
@PreAuthorize("isAuthenticated()") // All endpoints require authentication
public class AlertConfigurationController {

    private static final Logger log = LoggerFactory.getLogger(AlertConfigurationController.class);

    @Autowired
    private AlertConfigurationService alertService;

    /**
     * Gets the current user's alert configurations, paginated.
     * Can filter by active status using query parameter 'is_active=true/false'.
     * @param isActive Optional filter for active status (maps from is_active).
     * @param pageable Pagination/sorting info (e.g., ?page=0&size=10&sort=updated_at,desc).
     * @return Page of AlertConfigurationDto.
     */
    @GetMapping("/mine")
    public ResponseEntity<Page<AlertConfigurationDto>> getCurrentUserAlerts(
        @RequestParam(name = "is_active", required = false) Boolean isActive, // snake_case query param
        @PageableDefault(size = 10, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("Request received for current user's alerts: isActive={}, pageable={}", isActive, pageable);
        Page<AlertConfigurationDto> alertPage = alertService.findAllForCurrentUser(pageable, isActive);
        return ResponseEntity.ok(alertPage);
    }

    /**
     * Gets a specific alert configuration by ID, ensuring it belongs to the current user.
     * @param id The ID of the alert configuration.
     * @return The AlertConfigurationDto or 404 Not Found.
     */
    @GetMapping("/{id}")
    public ResponseEntity<AlertConfigurationDto> getAlertById(@PathVariable Long id) {
        log.info("Request received for user's own alert ID: {}", id);
        return alertService.findByIdForCurrentUser(id)
                           .map(ResponseEntity::ok)
                           .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Creates a new alert configuration for the current user.
     * @param createDto DTO with alert details (JSON expected in snake_case).
     * @return The created AlertConfigurationDto (JSON returned in snake_case).
     */
    @PostMapping
    public ResponseEntity<AlertConfigurationDto> createAlert(
        @Valid @RequestBody AlertConfigurationCreateUpdateDto createDto
    ) {
        log.info("Request received to create alert: cropVarietyId={}", createDto.getCropVarietyId());
        AlertConfigurationDto createdAlert = alertService.createAlert(createDto);
        return new ResponseEntity<>(createdAlert, HttpStatus.CREATED);
    }

    /**
     * Updates an existing alert configuration belonging to the current user.
     * @param id The ID of the alert to update.
     * @param updateDto DTO with updated details (JSON expected in snake_case).
     * @return The updated AlertConfigurationDto (JSON returned in snake_case).
     */
    @PutMapping("/{id}")
    public ResponseEntity<AlertConfigurationDto> updateAlert(
        @PathVariable Long id,
        @Valid @RequestBody AlertConfigurationCreateUpdateDto updateDto
    ) {
        log.info("Request received to update alert ID: {}", id);
        AlertConfigurationDto updatedAlert = alertService.updateAlert(id, updateDto);
        return ResponseEntity.ok(updatedAlert);
    }

    /**
     * Deletes an alert configuration belonging to the current user.
     * @param id The ID of the alert to delete.
     * @return 204 No Content on success.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAlert(@PathVariable Long id) {
        log.info("Request received to delete alert ID: {}", id);
        alertService.deleteAlert(id);
        return ResponseEntity.noContent().build();
    }
}
