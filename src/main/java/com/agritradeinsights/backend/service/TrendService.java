// --- service/TrendService.java (Updated Method Signature) ---
package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.PriceTrendDto;
import org.springframework.data.domain.Page; // Import Page
import org.springframework.data.domain.Pageable; // Import Pageable

import java.util.List;
import java.util.Optional;

/**
 * Service interface for calculating price trends.
 */
public interface TrendService {

    // Keep deprecated method if needed for backward compatibility temporarily
    List<PriceTrendDto> calculatePriceTrends(Long cropVarietyId, Long marketId);


    /**
     * Calculates and ranks price trends based on specified criteria, returning a Page.
     * Requires at least one filter (cropVarietyId, marketId, or region).
     * Sorting and pagination are handled by the Pageable object.
     *
     * @param period String representing the period (e.g., "7d", "30d").
     * @param cropVarietyId Optional filter by CropVariety ID.
     * @param marketId Optional filter by Market ID.
     * @param region Optional filter by Market region.
     * @param pageable Contains pagination (page, size) and sorting information.
     * @return A Page containing the sorted and paginated PriceTrendDto results.
     */
    Page<PriceTrendDto> getRankedPriceTrends( // Return Page<>
                                              String period,
                                              Optional<Long> cropVarietyId,
                                              Optional<Long> marketId,
                                              Optional<String> region,
                                              Pageable pageable // Use Pageable instead of limit/sort params
    );
}
