package com.agritradeinsights.backend.dto.market;

import com.agritradeinsights.backend.entity.enums.MarketDataType;
// Assuming Season will be passed as a String and validated/converted in service
// import com.agritradeinsights.backend.entity.enums.Season;

import com.fasterxml.jackson.annotation.JsonProperty;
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
public class MarketDataUpdateDto {

    // Most fields are optional for an update.
    // The service layer will apply changes for fields that are not null.

    private Long cropVarietyId;
    private Long marketId;
    private Long unitId; // For volume/production unit

    @PastOrPresent(message = "Data date must be in the past or present.")
    private LocalDate date;

    private MarketDataType dataType;
    private BigDecimal volume;
    private BigDecimal price;

    @Size(max = 255, message = "Source cannot exceed 255 characters.")
    private String source;

    // --- NEW FIELDS (also optional for update) ---
    @Min(value = 1900, message = "Crop year must be valid if provided.")
    @JsonProperty("crop_year")
    private Integer cropYear;

    @Size(max = 20, message = "Season string too long if provided")
    private String season; // e.g., "MONSOON", "WINTER". Service layer will convert to Enum.

    private BigDecimal area;
    private Long areaUnitId; // ID for the unit of area
    private BigDecimal actualYield;

    // Consider if any fields should be immutable once created (e.g., cropVarietyId or marketId on an existing record).
    // That logic would typically reside in the service layer.
}
