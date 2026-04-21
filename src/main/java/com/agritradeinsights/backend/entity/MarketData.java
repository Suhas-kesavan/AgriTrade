package com.agritradeinsights.backend.entity;

import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.entity.enums.Season; // New import
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;

@Entity
@Table(name = "market_data")
@Getter
@Setter
@NoArgsConstructor
public class MarketData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_variety_id", nullable = false)
    private CropVariety cropVariety;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "market_id", nullable = false)
    private Market market;

    @ManyToOne(fetch = FetchType.LAZY) // This 'unit' will be for 'volume' (production)
    @JoinColumn(name = "unit_id")
    private Unit unit;

    @NotNull
    @Column(nullable = false)
    private LocalDate date; // Date the data pertains to (derived from crop_year & season)

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "data_type", nullable = false, length = 20)
    private MarketDataType dataType;

    // 'volume' will store 'production' from the CSV
    @Column(precision = 19, scale = 4)
    private BigDecimal volume; // Represents PRODUCTION quantity

    @Column(precision = 10, scale = 2)
    private BigDecimal price; // Likely null for yield data imports

    @Size(max = 255) // Increased size for potentially more detailed source
    @Column(length = 255)
    private String source;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    // --- NEW FIELDS FOR YIELD DATA ---
    @Column(name = "crop_year")
    private Integer cropYear; // e.g., 2007 from CSV

    @Enumerated(EnumType.STRING)
    @Column(name = "season", length = 20) // Storing the original season string
    private Season season; // Parsed season from CSV

    @Column(name = "area", precision = 19, scale = 4) // For 'area' from CSV
    private BigDecimal area;

    @ManyToOne(fetch = FetchType.LAZY) // Unit for the 'area'
    @JoinColumn(name = "area_unit_id")
    private Unit areaUnit;

    // Renamed from 'yield' to 'actualYield' to avoid potential SQL keyword conflicts
    @Column(name = "actual_yield", precision = 19, scale = 4)
    private BigDecimal actualYield; // For 'yield' from CSV

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "price_unit_id") // Unit for the 'price' field
    private Unit priceUnit;

}
