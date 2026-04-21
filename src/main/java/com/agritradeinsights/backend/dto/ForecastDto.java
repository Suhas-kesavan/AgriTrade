package com.agritradeinsights.backend.dto; // Or dto.forecast

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ForecastDto {
    private Long id;
    private Long cropVarietyId;
    private String cropVarietyName; // Denormalized
    private LocalDate forecastDate;
    private LocalDate targetDate;
    private BigDecimal predictedVolume;
    private BigDecimal predictedPrice;
    private String modelUsed;
    private BigDecimal confidenceScore;
}
