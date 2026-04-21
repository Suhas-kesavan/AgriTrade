package com.agritradeinsights.backend.dto.market;

import com.agritradeinsights.backend.entity.enums.MarketDataType;
// Assuming Season will be passed as a String and validated/converted in service
// import com.agritradeinsights.backend.entity.enums.Season;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class MarketDataCreateDto {

    @NotNull(message = "Crop Variety ID is required.")
    private Long cropVarietyId;

    @NotNull(message = "Market ID is required.")
    private Long marketId;

    private Long unitId; // For volume/production unit, optional depending on dataType

    @NotNull(message = "Date is required.")
    @PastOrPresent(message = "Data date must be in the past or present.")
    private LocalDate date;

    @NotNull(message = "Data type is required.")
    private MarketDataType dataType;

    // Volume is required for PRODUCTION, SALES, DEMAND
    // Price is required for PRICE, SALES
    // Add custom validation groups if logic is complex based on dataType
    private BigDecimal volume;

    private BigDecimal price;

    @Size(max = 255, message = "Source cannot exceed 255 characters.")
    private String source;

    // --- NEW FIELDS ---
    @Min(value = 1900, message = "Crop year must be valid.")
    @JsonProperty("crop_year")
    private Integer cropYear; // Optional, but if provided, should be valid

    @Size(max = 20, message = "Season string too long")
    private String season; // e.g., "MONSOON", "WINTER". Service layer will convert to Enum.

    private BigDecimal area;

    private Long areaUnitId; // ID for the unit of area (e.g., Hectare)

    private BigDecimal actualYield;

    // Note: For fields like 'volume', 'price', 'area', 'actualYield',
    // you might want to add @DecimalMin("0.0") if they cannot be negative.
    // Ensure @NotNull is used where a field MUST be provided based on dataType,
    // or handle this logic in the service layer.
}
