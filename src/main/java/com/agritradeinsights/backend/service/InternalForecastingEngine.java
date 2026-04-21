  package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.ForecastDto;
import com.agritradeinsights.backend.entity.MarketData;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate; // Need target date

public interface InternalForecastingEngine {
    /**
     * Generates a forecast using internal logic.
     * @param cropVarietyId The ID of the crop variety to forecast.
     * @param targetDate The future date for the forecast.
     * @param historicalData Relevant historical market data.
     * @return Optional containing ForecastDto if successful, empty otherwise.
     */
    Optional<ForecastDto> generateForecast(Long cropVarietyId, LocalDate targetDate, List<MarketData> historicalData);
}
