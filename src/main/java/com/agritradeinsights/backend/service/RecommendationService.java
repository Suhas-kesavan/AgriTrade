package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.CropRecommendationDto;
import com.agritradeinsights.backend.dto.YieldRecommendationRequestDto;

import java.util.List;
import java.util.Map;

/**
 * Service interface for handling crop recommendations.
 */
public interface RecommendationService {

    /**
     * Gets yield recommendations for a given state, district, and year
     * by calling the external ML service after validating inputs.
     *
     * @param requestDto DTO containing state, district, cropYear.
     * @return Map where key is season name and value is list of recommendations.
     * @throws IllegalArgumentException if state or district is invalid based on reference data.
     */
    Map<String, List<CropRecommendationDto>> getYieldRecommendations(YieldRecommendationRequestDto requestDto);
}
