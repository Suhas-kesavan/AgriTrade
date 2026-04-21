package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.OperationalAlertCreateDto;
import com.agritradeinsights.backend.dto.OperationalAlertDto;
import com.agritradeinsights.backend.dto.OperationalAlertUpdateDto;
import com.agritradeinsights.backend.entity.enums.AlertSeverity;
import com.agritradeinsights.backend.entity.enums.AlertStatus;
import com.agritradeinsights.backend.entity.enums.ERole;
import com.agritradeinsights.backend.service.OperationalAlertService;
import com.google.common.base.CaseFormat; // For sort mapping
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * REST Controller for managing Operational/Regional Alerts.
 */
@RestController
@RequestMapping("/api/regional-alerts") // Base path as per frontend assumption
public class OperationalAlertController {

    private static final Logger log = LoggerFactory.getLogger(OperationalAlertController.class);

    @Autowired
    private OperationalAlertService alertService;

    /**
     * Creates a new operational alert.
     * Requires ADMIN or REGIONAL_OFFICER role.
     * @param createDto DTO with alert details.
     * @return The created OperationalAlertDto.
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'REGIONAL_OFFICER')")
    public ResponseEntity<OperationalAlertDto> createOperationalAlert(
            @Valid @RequestBody OperationalAlertCreateDto createDto
    ) {
        log.info("Request received to create operational alert: {}", createDto.getTitle());
        OperationalAlertDto createdAlert = alertService.createOperationalAlert(createDto);
        return new ResponseEntity<>(createdAlert, HttpStatus.CREATED);
    }

    /**
     * Gets a paginated and filtered list of operational alerts relevant to the current user.
     * Visibility depends on user role (Admin sees all, Officer sees relevant).
     * @param status Optional filter by AlertStatus.
     * @param severity Optional filter by AlertSeverity.
     * @param targetRegion Optional filter by target region (snake_case).
     * @param targetUserRoleStr Optional filter by target user role (snake_case string e.g., "ROLE_FARMER").
     * @param pageable Pagination and sorting information.
     * @return Page of OperationalAlertDto.
     */
    // --- UPDATED PATH to avoid conflict with /{id} ---
    @GetMapping("/list-mine") // Changed from "/mine"
    @PreAuthorize("isAuthenticated()") // Allow any authenticated user, service layer handles visibility
    public ResponseEntity<Page<OperationalAlertDto>> getFilteredOperationalAlerts(
            @RequestParam(name = "status", required = false) Optional<AlertStatus> status,
            @RequestParam(name = "severity", required = false) Optional<AlertSeverity> severity,
            @RequestParam(name = "target_region", required = false) Optional<String> targetRegion,
            @RequestParam(name = "target_user_role", required = false) Optional<String> targetUserRoleStr,
            @PageableDefault(size = 15, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("Request for filtered operational alerts: status={}, severity={}, region={}, roleStr={}, pageable={}",
                status, severity, targetRegion, targetUserRoleStr, pageable);

        Optional<ERole> targetUserRole = targetUserRoleStr
                .filter(s -> !s.isBlank())
                .map(s -> {
                    try { return ERole.valueOf(s.toUpperCase()); }
                    catch (IllegalArgumentException e) {
                        log.warn("Invalid target_user_role provided: {}", s);
                        return null;
                    }
                });

        Pageable mappedPageable = mapSortPropertiesToCamelCase(pageable);
        Page<OperationalAlertDto> alertPage = alertService.findFilteredOperationalAlerts(
                status, severity, targetRegion, targetUserRole, mappedPageable
        );
        return ResponseEntity.ok(alertPage);
    }

    /**
     * Gets a specific operational alert by its ID.
     * Requires ADMIN or REGIONAL_OFFICER (service layer should enforce visibility).
     * @param id The ID of the alert.
     * @return The OperationalAlertDto or 404 Not Found.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'REGIONAL_OFFICER')")
    public ResponseEntity<OperationalAlertDto> getOperationalAlertById(@PathVariable Long id) {
        log.info("Request received for operational alert ID: {}", id);
        return alertService.findOperationalAlertById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Updates an existing operational alert.
     * Requires ADMIN or REGIONAL_OFFICER (issuer/region specific).
     * @param id The ID of the alert to update.
     * @param updateDto DTO with updated details.
     * @return The updated OperationalAlertDto.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'REGIONAL_OFFICER')")
    public ResponseEntity<OperationalAlertDto> updateOperationalAlert(
            @PathVariable Long id,
            @Valid @RequestBody OperationalAlertUpdateDto updateDto
    ) {
        log.info("Request received to update operational alert ID: {}", id);
        OperationalAlertDto updatedAlert = alertService.updateOperationalAlert(id, updateDto);
        return ResponseEntity.ok(updatedAlert);
    }

    /**
     * Deletes an operational alert.
     * Requires ADMIN or REGIONAL_OFFICER (issuer/region specific).
     * @param id The ID of the alert to delete.
     * @return 204 No Content on success.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'REGIONAL_OFFICER')")
    public ResponseEntity<Void> deleteOperationalAlert(@PathVariable Long id) {
        log.info("Request received to delete operational alert ID: {}", id);
        alertService.deleteOperationalAlert(id);
        return ResponseEntity.noContent().build();
    }

    // Helper Method for Sort Mapping (Conditional Conversion)
    private Pageable mapSortPropertiesToCamelCase(Pageable pageable) {
        Sort originalSort = pageable.getSort();
        if (originalSort.isUnsorted()) return pageable;
        List<Sort.Order> mappedOrders = originalSort.stream()
                .map(order -> {
                    String property = order.getProperty();
                    String mappedProperty = property;
                    if (property.contains("_")) {
                        try { mappedProperty = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, property); }
                        catch (Exception e) { log.warn("Could not convert sort property '{}'", property); }
                    }
                    return order.isAscending() ? Sort.Order.asc(mappedProperty) : Sort.Order.desc(mappedProperty);
                })
                .collect(Collectors.toList());
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(mappedOrders));
    }
}
