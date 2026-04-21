package com.agritradeinsights.backend.dto.market; // or dto.insight

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class DemandSupplyInsightDto {
    private Long cropVarietyId;
    private String cropVarietyName;
    private String location;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal totalDemand;
    private BigDecimal totalProduction; // Or total sales as proxy for supply
    private BigDecimal deficitOrSurplus;
}
