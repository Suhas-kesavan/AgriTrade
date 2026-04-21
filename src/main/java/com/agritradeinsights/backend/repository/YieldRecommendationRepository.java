package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.YieldRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public interface YieldRecommendationRepository extends JpaRepository<YieldRecommendation, Long> {
    // Add custom query methods if needed, e.g.,:
    // boolean existsByRequestStateAndRequestDistrictAndRequestCropYearAndSeasonAndCropName(
    //        String requestState, String requestDistrict, Integer requestCropYear,
    //        com.agritradeinsights.backend.entity.enums.Season season, String cropName
    // );
    long countByRecommendationFetchDate(LocalDate fetchDate);
}
