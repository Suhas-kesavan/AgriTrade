package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.LocalPriceDto;
import com.agritradeinsights.backend.security.services.UserDetailsImpl; // For getting user ID
import com.agritradeinsights.backend.service.DashboardService; // Inject DashboardService (or FarmerDataService if created)
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST Controller for endpoints specific to the FARMER role.
 */
@RestController
@RequestMapping("/api/farmers/me") // Base path for current farmer's data
@PreAuthorize("hasRole('FARMER')") // Secure all endpoints for Farmer role
public class FarmerController {

    private static final Logger log = LoggerFactory.getLogger(FarmerController.class);

    // Inject the service containing the getFarmerLocalPrices method
    @Autowired
    private DashboardService dashboardService; // Or FarmerDataService

    /**
     * Gets the latest local market prices relevant to the current farmer's region.
     * @param limit Max number of price entries to return (default 5).
     * @return List of LocalPriceDto.
     */
    @GetMapping("/local-prices")
    public ResponseEntity<List<LocalPriceDto>> getFarmerLocalPrices(
            @RequestParam(name = "limit", defaultValue = "5") int limit
    ) {
        Long userId = getCurrentUserId(); // Use helper
        log.info("Request received for farmer local prices: userId={}, limit={}", userId, limit);

        // Validate limit
        if (limit <= 0) limit = 5;
        if (limit > 20) limit = 20; // Add a max limit

        List<LocalPriceDto> prices = dashboardService.getFarmerLocalPrices(userId, limit);
        // Jackson handles snake_case response
        return ResponseEntity.ok(prices);
    }

    // Add other farmer-specific endpoints here later (e.g., maybe specific reminder endpoints)


    // Helper method to get current user ID (could be moved to a utility class)
    // Ensure this helper exists and is accessible
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
         if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
             throw new IllegalStateException("Cannot determine current authenticated user.");
         }
         Object principal = authentication.getPrincipal();
         if (principal instanceof UserDetailsImpl) {
             return ((UserDetailsImpl) principal).getId();
         } else {
             log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
             throw new IllegalStateException("Unexpected principal type.");
         }
    }
}
