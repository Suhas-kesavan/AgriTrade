package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.ForecastDto;
import com.agritradeinsights.backend.entity.Forecast; // Import Forecast entity

import java.time.LocalDate;
import java.util.List;

/**
 * Service interface for managing and generating Forecasts.
 */
public interface ForecastService {

    /**
     * Gets or generates a forecast for a specific crop variety, target date, and location.
     * Implements the tiered logic: External API -> Internal Model -> Latest Saved -> Placeholder.
     *
     * @param cropVarietyId The ID of the CropVariety.
     * @param targetDate The future date for which the forecast is needed.
     * @param location Contextual location information (e.g., State name for external API).
     * @return A ForecastDto containing the best available forecast based on the tiered logic.
     */
    ForecastDto getForecast(Long cropVarietyId, LocalDate targetDate, String location);

    /**
     * Retrieves existing, previously saved forecasts for a specific crop variety,
     * starting from a given target date.
     *
     * @param varietyId The ID of the CropVariety.
     * @param fromTargetDate The minimum target date for the forecasts to retrieve (inclusive).
     * If null, defaults to fetching forecasts from today onwards.
     * @return A list of saved ForecastDto entries.
     */
    List<ForecastDto> getForecastsForVariety(Long varietyId, LocalDate fromTargetDate);

    /**
     * Saves a forecast result (typically generated internally or fetched externally)
     * to the database.
     *
     * @param forecast The Forecast entity object populated with prediction data.
     * @return The saved ForecastDto representation.
     */
    ForecastDto saveForecastResult(Forecast forecast);

    // Consider adding methods specific to other forecast types (e.g., yield) if needed later
}
