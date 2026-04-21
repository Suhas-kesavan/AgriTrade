package com.agritradeinsights.backend.entity;

import com.agritradeinsights.backend.entity.enums.Season;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "yield_recommendations", indexes = {
    @Index(name = "idx_yieldrec_location_year_season_crop", columnList = "requestState, requestDistrict, requestCropYear, season, cropName")
})
@Getter
@Setter
@NoArgsConstructor
public class YieldRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Information from the request to the Python API
    @NotBlank
    @Column(name = "request_state", nullable = false, length = 100)
    private String requestState;

    @NotBlank
    @Column(name = "request_district", nullable = false, length = 100)
    private String requestDistrict;

    @NotNull
    @Min(1990)
    @Column(name = "request_crop_year", nullable = false)
    private Integer requestCropYear;

    // Information from the recommendation response
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Season season; // e.g., MONSOON, WINTER from the API response map key

    @NotBlank
    @Column(name = "crop_name", nullable = false, length = 100)
    private String cropName; // The recommended crop

    // This district is part of the recommendation itself, could be same as requestDistrict or more specific if API allows
    @NotBlank
    @Column(name = "recommended_district", nullable = false, length = 100)
    private String recommendedDistrict;


    @NotNull
    @Column(name = "predicted_yield", nullable = false, precision = 19, scale = 4)
    private BigDecimal predictedYield;

    @NotNull
    @Column(name = "recommendation_fetch_date", nullable = false)
    private LocalDate recommendationFetchDate; // Date when this recommendation was fetched

    // Optional: Link to existing entities if you want direct relationships
    // @ManyToOne(fetch = FetchType.LAZY)
    // @JoinColumn(name = "crop_id")
    // private Crop crop; // If you map cropName to an existing Crop entity

    // @ManyToOne(fetch = FetchType.LAZY)
    // @JoinColumn(name = "market_id")
    // private Market market; // If you map state/district to an existing Market entity

    public YieldRecommendation(String requestState, String requestDistrict, Integer requestCropYear,
                               Season season, String cropName, String recommendedDistrict, BigDecimal predictedYield,
                               LocalDate recommendationFetchDate) {
        this.requestState = requestState;
        this.requestDistrict = requestDistrict;
        this.requestCropYear = requestCropYear;
        this.season = season;
        this.cropName = cropName;
        this.recommendedDistrict = recommendedDistrict;
        this.predictedYield = predictedYield;
        this.recommendationFetchDate = recommendationFetchDate;
    }
}
