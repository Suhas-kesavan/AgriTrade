package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.CropVariety;
import com.agritradeinsights.backend.entity.Forecast;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ForecastRepository extends JpaRepository<Forecast, Long> {

    // Add this method
    void deleteAllByCropVariety(CropVariety cropVariety);
    List<Forecast> findByCropVarietyIdAndTargetDateGreaterThanEqualOrderByTargetDateAsc(Long cropVarietyId, LocalDate fromDate);
    Optional<Forecast> findFirstByCropVarietyIdOrderByForecastDateDesc(Long cropVarietyId); // Get latest forecast for a variety

    List<Forecast> findAllByCropVariety(CropVariety variety);
}
