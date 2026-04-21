package com.agritradeinsights.backend.dto.market;

import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.fasterxml.jackson.annotation.JacksonAnnotation;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant; // Use Instant for createdAt
import java.time.LocalDate;

/**
 * DTO for representing MarketData (historical data entries) to the client.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MarketDataDto {
    private Long id;

    // Crop Variety Info (from relationship)
    private Long cropVarietyId;
    private String cropVarietyName; // Denormalized

    // Market Info (from relationship)
    private Long marketId;
    private String marketName; // Denormalized
    private String marketLocation; // e.g., District
    private String marketRegion;   // e.g., State

    // Unit Info (from relationship)
    private Long unitId; // Can be null
    private String unitName; // Can be null
    private String unitAbbreviation;

    // Core Data
    private LocalDate date;
    private MarketDataType dataType;
    private BigDecimal volume; // Can be null
    private BigDecimal price; // Can be null (e.g., for PRODUCTION type)
    private String source;
    private Instant createdAt;

    @JsonProperty("crop_year")
    private Integer cropYear;
    private String season; // String representation of the Season enum
    private BigDecimal area;
    private Long areaUnitId; // ID for the unit of area (e.g., Hectare)
    private String areaUnitName;
    private String areaUnitAbbreviation;
    private BigDecimal actualYield;


}
