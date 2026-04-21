package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.FarmerDashboardDto;
import com.agritradeinsights.backend.dto.OfficerDashboardDto;
import com.agritradeinsights.backend.dto.TraderDashboardDto;
import com.agritradeinsights.backend.security.services.UserDetailsImpl; // For getting user ID
import com.agritradeinsights.backend.service.DashboardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST Controller for providing data for role-specific dashboards.
 */
@RestController
@RequestMapping("/api/dashboard") // Base path for dashboards
public class DashboardController {

    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);

    @Autowired
    private DashboardService dashboardService;

    /**
     * Gets aggregated data for the Farmer dashboard.
     * Requires FARMER role.
     * @return FarmerDashboardDto.
     */
    @GetMapping("/farmer")
    @PreAuthorize("hasRole('FARMER')")
    public ResponseEntity<FarmerDashboardDto> getFarmerDashboard() {
        Long userId = getCurrentUserId(); // Use helper method
        log.info("Request received for farmer dashboard data for user ID: {}", userId);
        FarmerDashboardDto dashboardData = dashboardService.getFarmerDashboardData(userId);
        // DTO uses camelCase, Jackson converts to snake_case JSON response
        return ResponseEntity.ok(dashboardData);
    }

    // Add endpoints for other roles later:
    // @GetMapping("/officer")
    // @PreAuthorize("hasRole('REGIONAL_OFFICER')")
    // public ResponseEntity<OfficerDashboardDto> getOfficerDashboard() { ... }

    // @GetMapping("/trader")
    // @PreAuthorize("hasRole('TRADER')")
    // public ResponseEntity<TraderDashboardDto> getTraderDashboard() { ... }


    // Helper method to get current user ID (could be moved to a utility class)
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
         if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
             throw new IllegalStateException("Cannot determine current authenticated user for dashboard.");
         }
         Object principal = authentication.getPrincipal();
         if (principal instanceof UserDetailsImpl) {
             return ((UserDetailsImpl) principal).getId();
         } else {
             log.error("Dashboard Security Principal is not UserDetailsImpl: {}", principal.getClass().getName());
             throw new IllegalStateException("Unexpected principal type for dashboard.");
         }
    }


    @GetMapping("/officer") // Or /regional-officer
    @PreAuthorize("hasRole('REGIONAL_OFFICER')") // Make sure this role exists in ERole/DB
    public ResponseEntity<OfficerDashboardDto> getOfficerDashboard() {
        Long userId = getCurrentUserId();
        log.info("Request received for officer dashboard data for user ID: {}", userId);
        OfficerDashboardDto dashboardData = dashboardService.getOfficerDashboardData(userId);
        // DTO uses camelCase, Jackson converts to snake_case JSON response
        return ResponseEntity.ok(dashboardData);
    }


    @GetMapping("/trader")
    @PreAuthorize("hasRole('TRADER')") // Make sure ROLE_TRADER exists
    public ResponseEntity<TraderDashboardDto> getTraderDashboard() {
        Long userId = getCurrentUserId();
        log.info("Request received for trader dashboard data for user ID: {}", userId);
        TraderDashboardDto dashboardData = dashboardService.getTraderDashboardData(userId);
        // DTO uses camelCase, Jackson converts to snake_case JSON response
        return ResponseEntity.ok(dashboardData);
    }


}
