package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.AlertCondition;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * DTO for representing an AlertConfiguration to the client.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AlertConfigurationDto {
    private Long id;

    // Crop Variety Info
    private Long cropVarietyId; // Mapped to crop_variety_id
    private String cropVarietyName; // Denormalized

    // Market Info (Optional)
    private Long marketId; // Mapped to market_id, can be null
    private String marketName; // Denormalized, can be null

    private BigDecimal priceThreshold; // Mapped to price_threshold
    private AlertCondition condition;
    private boolean isActive; // Mapped to is_active
    private Instant createdAt; // Mapped to created_at
    private Instant updatedAt; // Mapped to updated_at
}
