package com.agritradeinsights.backend.dto.external;

import com.fasterxml.jackson.annotation.JsonProperty; // Use if not using global snake_case for client
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO for the request body sent to the Python /predict endpoint.
 * Uses explicit @JsonProperty to match Python API's expected keys exactly.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PricePredictionRequestDto {

    @JsonProperty("Commodity") // Matches Python API key exactly
    private String commodity; // Corresponds to CropVariety name

    @JsonProperty("Date") // Matches Python API key exactly
    private String date; // Format "YYYY-MM-DD"

    @JsonProperty("state") // Matches Python API key exactly
    private String state; // State name
}
