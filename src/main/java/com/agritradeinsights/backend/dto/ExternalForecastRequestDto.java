package com.agritradeinsights.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class ExternalForecastRequestDto {
    private Long cropVarietyId;
    private String location; // Optional
    private LocalDate forecastTargetDate; // Or target period start/end
    private int forecastHorizon; // e.g., number of days/weeks/months to forecast
    private List<HistoricalDataPoint> historicalData; // List of past data points

    // Inner class for historical data points
    @Getter
    @Setter
    @AllArgsConstructor
    public static class HistoricalDataPoint {
        private LocalDate date;
        private String dataType; // e.g., "SALES_VOLUME", "PRICE"
        private java.math.BigDecimal value;
    }
}
