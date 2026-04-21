package com.agritradeinsights.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * DTO representing calculated price trend data for a specific period.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PriceTrendDto {

    private Long cropVarietyId; // Mapped to crop_variety_id
    private String cropVarietyName; // Denormalized

    private Long marketId; // Mapped to market_id
    private String marketName; // Denormalized

    private String period; // e.g., "7d", "30d", "90d"
    private BigDecimal priceChangePercentage; // Mapped to price_change_percentage (Nullable)
    private BigDecimal movingAverage; // Mapped to moving_average (Nullable)
    private Integer dataPoints; // Number of data points used for calculation
}
