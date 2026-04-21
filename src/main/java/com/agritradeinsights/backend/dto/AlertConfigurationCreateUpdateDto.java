package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.AlertCondition;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * DTO for creating or updating an AlertConfiguration.
 * Java fields use camelCase. Jackson handles snake_case JSON request body.
 */
@Getter
@Setter
public class AlertConfigurationCreateUpdateDto {

    @NotNull(message = "Crop Variety ID cannot be null")
    private Long cropVarietyId; // Mapped from crop_variety_id

    // Market ID is optional
    private Long marketId; // Mapped from market_id

    @NotNull(message = "Price threshold must be provided")
    @Positive(message = "Price threshold must be positive")
    private BigDecimal priceThreshold; // Mapped from price_threshold

    @NotNull(message = "Alert condition (ABOVE/BELOW) must be specified")
    private AlertCondition condition;

    // If not provided on update, should default to true or keep existing?
    // Let's default to true on create, allow update.
    private Boolean isActive = true; // Mapped from is_active
}
