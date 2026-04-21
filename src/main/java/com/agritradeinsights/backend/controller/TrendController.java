// --- controller/TrendController.java (Updated) ---
package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.PriceTrendDto;
import com.agritradeinsights.backend.service.TrendService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page; // Import Page
import org.springframework.data.domain.Pageable; // Import Pageable
import org.springframework.data.domain.Sort; // Import Sort
import org.springframework.data.web.PageableDefault; // Import PageableDefault
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List; // Keep List for error response type
import java.util.Map;
import java.util.Optional;

/**
 * REST Controller for retrieving calculated price trends.
 */
@RestController
@RequestMapping("/api/prices/trends")
public class TrendController {

    private static final Logger log = LoggerFactory.getLogger(TrendController.class);

    @Autowired
    private TrendService trendService;

    /**
     * Gets ranked and paginated price trends based on specified criteria.
     * Requires 'period' and at least one filter (crop_variety_id, market_id, region).
     * Supports pagination and sorting via Pageable parameters (e.g., ?page=0&size=10&sort=price_change_percentage,desc).
     *
     * @param period Required period string (e.g., "7d", "30d").
     * @param cropVarietyId Optional filter by CropVariety ID.
     * @param marketId Optional filter by Market ID.
     * @param region Optional filter by Market region.
     * @param pageable Contains pagination and sorting info from query params.
     * @return Page of ranked PriceTrendDto objects or error response.
     */
    @GetMapping
    @PreAuthorize("isAuthenticated()") // Secure for logged-in users
    public ResponseEntity<?> getRankedPriceTrends( // Return ResponseEntity<?>
                                                   @RequestParam(name = "period") String period, // Required
                                                   @RequestParam(name = "crop_variety_id", required = false) Optional<Long> cropVarietyId,
                                                   @RequestParam(name = "market_id", required = false) Optional<Long> marketId,
                                                   @RequestParam(name = "region", required = false) Optional<String> region,
                                                   // Add Pageable parameter, remove individual sort/limit params
                                                   @PageableDefault(size = 10, sort = "price_change_percentage", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("Request received for ranked price trends: period={}, varietyId={}, marketId={}, region={}, pageable={}",
                period, cropVarietyId, marketId, region, pageable);
        try {
            // Service now accepts Pageable directly
            Page<PriceTrendDto> trendsPage = trendService.getRankedPriceTrends(
                    period, cropVarietyId, marketId, region, pageable // Pass Pageable
            );
            // Return the Page object
            return ResponseEntity.ok(trendsPage);

        } catch (IllegalArgumentException e) {
            log.warn("Bad request for ranked trends: {}", e.getMessage());
            Map<String, String> errorDetail = Map.of("detail", e.getMessage());
            return ResponseEntity.badRequest().body(errorDetail);
        } catch (Exception e) {
            log.error("Error calculating ranked price trends: {}", e.getMessage(), e);
            Map<String, String> errorDetail = Map.of("detail", "An internal error occurred while calculating trends.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorDetail);
        }
    }
}
