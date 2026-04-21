package com.agritradeinsights.backend.client;

import com.agritradeinsights.backend.dto.CropRecommendationDto;
import com.agritradeinsights.backend.dto.ExternalForecastRequestDto; // Keep if used elsewhere potentially
import com.agritradeinsights.backend.dto.ForecastDto;
import com.agritradeinsights.backend.dto.YieldRecommendationRequestDto;
import com.agritradeinsights.backend.dto.external.PricePredictionRequestDto;
import com.agritradeinsights.backend.dto.external.PricePredictionResponseDto;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Interface for clients interacting with external forecasting services.
 */
public interface ExternalForecastClient {

    /**
     * Fetches a price prediction from the external Python API.
     * @param requestData DTO containing commodity, date, state.
     * @return Optional containing the response DTO if successful.
     */
    Optional<PricePredictionResponseDto> predictPrice(PricePredictionRequestDto requestData); // Method signature added

    /**
     * Fetches a generic forecast from an external source (currently stubbed/unused).
     * Returns Optional.empty() if the API is disabled, fails, or returns no result.
     */
    Optional<ForecastDto> fetchExternalForecast(ExternalForecastRequestDto requestData);

    Optional<Map<String, List<CropRecommendationDto>>> getYieldRecommendations(YieldRecommendationRequestDto requestData); // <<< NEW METHOD

}
