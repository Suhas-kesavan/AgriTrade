package com.agritradeinsights.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "forecasts")
@Getter
@Setter
@NoArgsConstructor
public class Forecast {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_variety_id", nullable = false)
    private CropVariety cropVariety;

    @NotNull
    @Column(nullable = false)
    private LocalDate forecastDate; // When the forecast was generated

    @NotNull
    @Column(nullable = false)
    private LocalDate targetDate; // The date the forecast applies to (e.g., end of next month)

    @Column(precision = 19, scale = 4)
    private BigDecimal predictedVolume; // Forecasted volume (demand/supply)

    @Column(precision = 10, scale = 2)
    private BigDecimal predictedPrice; // Forecasted price

    @Size(max = 50)
    @Column(length = 50)
    private String modelUsed; // Name/version of the forecasting model

    @Column(precision = 5, scale = 4)
    private BigDecimal confidenceScore; // Confidence level (0.0 to 1.0)

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now(); // When the record was created
}
