package com.agritradeinsights.backend.dto.market; // Or dto.market.request

import com.agritradeinsights.backend.entity.enums.MarketDataType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Getter @Setter
public class MarketDataCreateRequest {
    @NotNull private Long cropVarietyId;
    @NotNull private LocalDate date;
    @Size(max = 100) private String location;
    @NotNull private MarketDataType dataType;
    private BigDecimal volume; // Allow null if only price is relevant, etc.
    private BigDecimal price;
    @Size(max = 100) private String source;
}
