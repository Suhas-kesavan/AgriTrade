package com.agritradeinsights.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO representing a recent local market price entry for the Farmer Widget.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LocalPriceDto {
    // Using variety name and market name directly for simplicity
    private String cropVarietyName; // Mapped from crop_variety_name
    private String marketName;      // Mapped from market_name
    private LocalDate date;         // Date of the price entry
    private BigDecimal price;       // The price value
    private String unitName;        // e.g., "Quintal" (mapped from unit_name)
    // No ID needed for this display DTO
}
