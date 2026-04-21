package com.agritradeinsights.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class YieldCropRecommendationDto {
    private String crop;
    private String district;
    @JsonProperty("predicted_yield")
    private Double predictedYield;
}
