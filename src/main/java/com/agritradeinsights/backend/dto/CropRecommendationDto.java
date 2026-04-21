package com.agritradeinsights.backend.dto;
// --- Response DTOs ---

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Represents a single crop recommendation within a season.
 * Java fields use camelCase. Jackson config handles snake_case JSON response keys.
 */
@Getter
@Setter
@NoArgsConstructor
public class CropRecommendationDto {
    private String crop;
    private String district;
    private Double predictedYield; // Mapped from "predicted_yield"
}

/**
 * Represents the overall response from the /yield-recommendation endpoint.
 * It's a Map where keys are season names (String) and values are lists of recommendations.
 * Using Map<String, List<CropRecommendationDto>> directly as the response type
 * in the WebClient call and Controller is often simplest.
 * Alternatively, create a wrapper DTO if needed, but Map is usually sufficient.
 * Example: Map<String, List<CropRecommendationDto>> response;
 */
 // No specific wrapper DTO needed if using Map<String, List<CropRecommendationDto>> directly.
