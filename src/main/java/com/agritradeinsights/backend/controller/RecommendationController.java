package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.CropRecommendationDto;
import com.agritradeinsights.backend.dto.YieldRecommendationRequestDto;
import com.agritradeinsights.backend.service.RecommendationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for providing crop yield recommendations.
 */
@RestController
@RequestMapping("/api/recommendations") // Base path for recommendations
public class RecommendationController {

    private static final Logger log = LoggerFactory.getLogger(RecommendationController.class);

    @Autowired
    private RecommendationService recommendationService;

    /**
     * Gets crop yield recommendations based on state, district, and year.
     * Requires authentication.
     * @param requestDto DTO containing state, district, cropYear (JSON expected in snake_case).
     * @return Map where keys are seasons and values are lists of recommendations, or error response.
     */
    @PostMapping("/yield")
    @PreAuthorize("isAuthenticated()") // Secure for logged-in users (e.g., Farmer)
    public ResponseEntity<?> getYieldRecommendations( // Return ResponseEntity<?>
        @Valid @RequestBody YieldRecommendationRequestDto requestDto
    ) {
        log.info("Request received for yield recommendations: State={}, District={}, Year={}",
                 requestDto.getState(), requestDto.getDistrict(), requestDto.getCropYear());
        try {
            Map<String, List<CropRecommendationDto>> recommendations =
                recommendationService.getYieldRecommendations(requestDto);
            // Return the Map directly, Jackson handles serialization (keys as strings, values as lists of objects)
            return ResponseEntity.ok(recommendations);
        } catch (IllegalArgumentException e) {
            log.warn("Bad request for yield recommendations: {}", e.getMessage());
            // Return 400 Bad Request with standard error detail
            Map<String, String> errorDetail = Map.of("detail", e.getMessage());
            return ResponseEntity.badRequest().body(errorDetail);
        } catch (Exception e) {
             log.error("Error getting yield recommendations: {}", e.getMessage(), e);
             Map<String, String> errorDetail = Map.of("detail", "An internal error occurred while fetching recommendations.");
             return ResponseEntity.internalServerError().body(errorDetail);
        }
    }
}
