package com.agritradeinsights.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/**
 * DTO for the request body sent to the Python /yield-recommendation endpoint.
 * Java fields use camelCase. Jackson config handles snake_case JSON request keys.
 */
@Getter
@Setter
@NoArgsConstructor
public class YieldRecommendationRequestDto {

    @NotBlank(message = "State cannot be blank")
    @JsonProperty("state") // Maps JSON key to Java field
    private String state; // Mapped from "state" JSON key

    @NotBlank(message = "District cannot be blank")
    @JsonProperty("district") // Maps JSON key to Java field
    private String district; // Mapped from "district" JSON key

    @NotNull(message = "Crop year cannot be null")
    @JsonProperty("crop_year") // Maps JSON key to Java field
    @Min(value = 1990, message = "Crop year seems invalid") // Basic validation
    private Integer cropYear; // Mapped from "crop_year" JSON key
}
