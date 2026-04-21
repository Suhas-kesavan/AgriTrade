package com.agritradeinsights.backend.dto.market;

import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.entity.enums.Season;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat; // For date parsing

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO to hold filter criteria for querying MarketData.
 * Fields are camelCase, corresponding query parameters will be snake_case.
 */
@Getter
@Setter
public class MarketDataFilterDto {
    private Long cropVarietyId; // filter by crop_variety_id
    private Long marketId;      // filter by market_id
    private Long unitId;        // filter by unit_id
    private MarketDataType dataType; // filter by data_type

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate; // filter by start_date

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;   // filter by end_date

    private String source;      // filter by source

    @JsonProperty("crop_year")
    private Integer cropYear;
    private Season season; // Use the Season enum for type safety in query params
    private Long areaUnitId;

     private BigDecimal minArea;
     private BigDecimal maxArea;
     private BigDecimal minActualYield;
     private BigDecimal maxActualYield;

}
