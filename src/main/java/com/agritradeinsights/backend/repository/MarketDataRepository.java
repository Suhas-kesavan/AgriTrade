package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.CropVariety;
import com.agritradeinsights.backend.entity.Market;
import com.agritradeinsights.backend.entity.MarketData;
import com.agritradeinsights.backend.entity.enums.MarketDataType;
// Ensure Season is imported if you add methods filtering by it
// import com.agritradeinsights.backend.entity.enums.Season;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest; // Keep if used by specific queries, though Pageable is more common in params
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface MarketDataRepository extends JpaRepository<MarketData, Long>, JpaSpecificationExecutor<MarketData> {

    // Existing methods are fine.

    List<MarketData> findByCropVarietyIdAndDateBetweenOrderByDateAsc(Long cropVarietyId, LocalDate startDate, LocalDate endDate);

    List<MarketData> findByMarketRegionAndDataTypeAndDateBetween(String marketRegion, MarketDataType dataType, LocalDate startDate, LocalDate endDate);

    boolean existsByUnitId(Long id); // Checks if a unit is used in any MarketData

    // Consider if this is still needed or if filtering by source is more relevant
    long countByCreatedAtAfter(Instant twentyFourHoursAgo);

    Optional<MarketData> findFirstByCropVarietyIdAndDataTypeAndPriceNotNull(Long id, MarketDataType marketDataType, PageRequest latestFirst);

    Optional<MarketData> findFirstByCropVarietyIdAndMarketIdAndDataTypeAndPriceNotNull(Long id, Long id1, MarketDataType marketDataType, PageRequest latestFirst);

    long countByMarketRegionAndCreatedAtAfter(String region, Instant startOfDay);

    @Query("SELECT md FROM MarketData md " +
            "LEFT JOIN FETCH md.cropVariety cv " +
            "LEFT JOIN FETCH md.market m " +
            "LEFT JOIN FETCH md.unit u " +
            // If areaUnit is consistently populated and needed, you might fetch it too:
            // "LEFT JOIN FETCH md.areaUnit au " +
            "WHERE md.dataType = :dataType AND md.price IS NOT NULL " + // This query is specific to price data
            "AND cv.id IN :varietyIds AND m.id IN :marketIds " +
            "AND md.date BETWEEN :startDate AND :endDate " +
            "ORDER BY md.date DESC")
    List<MarketData> findPriceDataForCombinations(
            @Param("varietyIds") Collection<Long> varietyIds,
            @Param("marketIds") Collection<Long> marketIds,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("dataType") MarketDataType dataType
    );

    boolean existsByMarketId(Long marketId); // Checks if a market is used

    @Query("SELECT md FROM MarketData md " +
            "LEFT JOIN FETCH md.cropVariety cv " +
            "LEFT JOIN FETCH md.market m " +
            "LEFT JOIN FETCH md.unit u " +
            // "LEFT JOIN FETCH md.areaUnit au " +
            "WHERE md.dataType = :dataType AND md.price IS NOT NULL " +
            "AND md.date = (" +
            "  SELECT MAX(md2.date) FROM MarketData md2 " +
            "  WHERE md2.cropVariety = md.cropVariety AND md2.market = md.market " +
            "  AND md2.dataType = :dataType AND md2.price IS NOT NULL" +
            ")")
    List<MarketData> findLatestPriceDataForEachVarietyAndMarket(@Param("dataType") MarketDataType dataType);

    @Query("SELECT md FROM MarketData md " +
            "JOIN FETCH md.cropVariety cv " +
            "JOIN FETCH md.market m " +
            "LEFT JOIN FETCH md.unit u " +
            // "LEFT JOIN FETCH md.areaUnit au " +
            "WHERE m.region = :region AND md.dataType = :dataType AND md.price IS NOT NULL " +
            "ORDER BY md.date DESC, md.createdAt DESC")
    List<MarketData> findLatestPricesByMarketRegion(
            @Param("region") String region,
            @Param("dataType") MarketDataType dataType,
            Pageable pageable
    );

    // Methods used by DataLoader
    boolean existsBySource(String sourceTag);

    // Changed return type to long to match potential JpaRepository count methods,
    // but your previous DataLoader might have been fine with int if the numbers are small.
    // This specific method is not used by the latest DataLoader if old mock generation is removed.
    long countBySourceNot(String sourceTag); // If used, ensure DataLoader uses long for comparison.

    // **Potential New Methods (Optional - if JpaSpecificationExecutor isn't used or for common queries):**
     Page<MarketData> findByCropYear(Integer cropYear, Pageable pageable);
     Page<MarketData> findBySeason(com.agritradeinsights.backend.entity.enums.Season season, Pageable pageable);
     Page<MarketData> findBySource(String source, Pageable pageable);

    boolean existsByCropVarietyAndMarketAndDateAndSource(CropVariety v, Market m, LocalDate targetDate, String forecastedPriceSourceTag);
    // Add this method (or similar like deleteAllByCropVarietyId)
    void deleteAllByCropVariety(CropVariety cropVariety);

    List<MarketData> findAllByCropVariety(CropVariety variety);
}
