package com.agritradeinsights.backend.dto.external;

import com.fasterxml.jackson.annotation.JsonProperty; // Use if needed
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * DTO representing the response from the Python /predict endpoint.
 * Jackson's global snake_case config should handle predicted_price mapping.
 */
@Getter
@Setter
@NoArgsConstructor
public class PricePredictionResponseDto {

    // Jackson should map this from "predicted_price" JSON key
    private BigDecimal predictedPrice;

    // Include error field if the Python API might return structured errors
    // private String error;
}
