package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.PriceTrendDto;
import com.agritradeinsights.backend.entity.CropVariety;
import com.agritradeinsights.backend.entity.Market;
import com.agritradeinsights.backend.entity.MarketData;
import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.repository.CropVarietyRepository;
import com.agritradeinsights.backend.repository.MarketDataRepository;
import com.agritradeinsights.backend.repository.MarketRepository;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.agritradeinsights.backend.entity.MarketData; // Import static metamodel
import jakarta.persistence.criteria.Predicate; // Import Predicate
import org.springframework.data.jpa.domain.Specification; // Import Specification
import org.springframework.util.StringUtils; // Import StringUtils
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true) // Mostly read operations
public class TrendServiceImpl implements TrendService {

    private static final Logger log = LoggerFactory.getLogger(TrendServiceImpl.class);
    private static final int MAX_HISTORY_DAYS = 90; // Fetch up to 90 days for calculations
    private static final int[] TREND_PERIODS = {7, 30, 90}; // Days for trend calculation
    private static final int MAX_HISTORY_DAYS_FOR_TREND = 90;
    private static final int MAX_TRENDS_TO_FETCH = 5;

    @Autowired
    private MarketDataRepository marketDataRepository;
    @Autowired
    private CropVarietyRepository cropVarietyRepository;
    @Autowired
    private MarketRepository marketRepository;

    @Override
    public List<PriceTrendDto> calculatePriceTrends(Long cropVarietyId, Long marketId) {
        // This deprecated method cannot easily return multiple periods with the new paginated one.
        // It might be better to remove it or have it return only one default period.
        // For now, let it return an empty list or throw UnsupportedOperationException.
        log.warn("Deprecated calculatePriceTrends called and will return empty list.");
        return Collections.emptyList();
        // Or: throw new UnsupportedOperationException("Use getRankedPriceTrends with Pageable");
    }


    @Override
    public Page<PriceTrendDto> getRankedPriceTrends( // Return Page<>
                                                     String period,
                                                     Optional<Long> cropVarietyId,
                                                     Optional<Long> marketId,
                                                     Optional<String> region,
                                                     Pageable pageable // Accept Pageable
    ) {
        log.info("Calculating ranked trends: period={}, varietyId={}, marketId={}, region={}, pageable={}",
                period, cropVarietyId, marketId, region, pageable);

        // 1. Validate Input (remains the same)
        if (!StringUtils.hasText(period)) throw new IllegalArgumentException("Period parameter (e.g., '7d', '30d') is required.");
        if (cropVarietyId.isEmpty() && marketId.isEmpty() && region.isEmpty()) throw new IllegalArgumentException("At least one filter (crop_variety_id, market_id, or region) is required.");
        int periodDays = parsePeriod(period);
        if (periodDays <= 0) throw new IllegalArgumentException("Invalid period format. Use 'Nd' where N is number of days (e.g., '7d').");

        // 2. Determine Date Range (remains the same)
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(Math.max(periodDays, MAX_HISTORY_DAYS_FOR_TREND));

        // 3. Build Specification (remains the same)
        Specification<MarketData> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            // --- Use String attribute names ---
            predicates.add(cb.equal(root.get("dataType"), MarketDataType.PRICE)); // Use string "dataType"
            predicates.add(cb.isNotNull(root.get("price"))); // Use string "price"
            predicates.add(cb.between(root.get("date"), startDate, endDate)); // Use string "date"

            cropVarietyId.ifPresent(id -> predicates.add(cb.equal(root.get("cropVariety").get("id"), id))); // Access nested ID
            marketId.ifPresent(id -> predicates.add(cb.equal(root.get("market").get("id"), id))); // Access nested ID
            region.ifPresent(reg -> predicates.add(cb.equal(root.get("market").get("region"), reg))); // Access nested region
            // --- End String attribute names ---

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        // 4. Fetch Historical Data (remains the same)
        // Fetch ALL matching data first, sort/paginate later after calculation
        List<MarketData> historicalData = marketDataRepository.findAll(spec); // Fetch all matching spec
        log.debug("Fetched {} relevant price data points for ranked trend calculation.", historicalData.size());
        if (historicalData.isEmpty()) {
            return Page.empty(pageable); // Return empty page if no source data
        }

        // 5. Group Data by Variety and Market (remains the same)
        Map<String, List<MarketData>> groupedData = historicalData.stream()
                .filter(md -> md.getCropVariety() != null && md.getMarket() != null)
                .collect(Collectors.groupingBy(md -> md.getCropVariety().getId() + "-" + md.getMarket().getId()));

        // 6. Calculate Trend for Each Group (remains the same)
        List<PriceTrendDto> calculatedTrends = new ArrayList<>();
        LocalDate periodStartDate = endDate.minusDays(periodDays - 1);
        for (Map.Entry<String, List<MarketData>> entry : groupedData.entrySet()) {
            List<MarketData> comboData = entry.getValue();
            comboData.sort(Comparator.comparing(MarketData::getDate)); // Sort asc

            Optional<MarketData> firstDataOpt = comboData.stream().filter(d -> !d.getDate().isBefore(periodStartDate)).findFirst();
            Optional<MarketData> lastDataOpt = comboData.stream().filter(d -> !d.getDate().isBefore(periodStartDate) && !d.getDate().isAfter(endDate)).reduce((f, s) -> s);

            if (firstDataOpt.isPresent() && lastDataOpt.isPresent()) {
                // ... (same logic as before to calculate trendDto.priceChangePercentage) ...
                MarketData firstData = firstDataOpt.get();
                MarketData lastData = lastDataOpt.get();
                if (periodDays > 1 && firstData.getDate().isEqual(lastData.getDate()) && comboData.size() < 2) continue;

                PriceTrendDto trendDto = new PriceTrendDto();
                trendDto.setCropVarietyId(firstData.getCropVariety().getId());
                trendDto.setCropVarietyName(firstData.getCropVariety().getName());
                trendDto.setMarketId(firstData.getMarket().getId());
                trendDto.setMarketName(firstData.getMarket().getName());
                trendDto.setPeriod(period);
                trendDto.setDataPoints(comboData.size());

                BigDecimal startPrice = firstData.getPrice();
                BigDecimal endPrice = lastData.getPrice();
                if (startPrice != null && startPrice.compareTo(BigDecimal.ZERO) != 0 && endPrice != null) {
                    BigDecimal change = endPrice.subtract(startPrice);
                    BigDecimal percentageChange = change.multiply(BigDecimal.valueOf(100)).divide(startPrice, 2, RoundingMode.HALF_UP);
                    trendDto.setPriceChangePercentage(percentageChange);
                }
                // Omit moving average calculation for simplicity here

                if (trendDto.getPriceChangePercentage() != null) {
                    calculatedTrends.add(trendDto);
                }
            }
        }

        // 7. Sort the FULL Results based on Pageable's Sort info
        Sort sort = pageable.getSort();
        if (sort.isSorted()) {
            calculatedTrends.sort(buildTrendComparator(sort));
        } else {
            // Default sort if none provided (e.g., descending % change)
            calculatedTrends.sort(buildTrendComparator(Sort.by(Sort.Direction.DESC, "price_change_percentage")));
        }

        // 8. Manually Apply Pagination to the sorted list
        int startOffset = (int) pageable.getOffset();
        int endOffset = Math.min((startOffset + pageable.getPageSize()), calculatedTrends.size());

        List<PriceTrendDto> pageContent = (startOffset >= calculatedTrends.size())
                ? Collections.emptyList()
                : calculatedTrends.subList(startOffset, endOffset);

        // 9. Create and Return Page object
        return new PageImpl<>(pageContent, pageable, calculatedTrends.size());
    }

    // Helper to build Comparator based on Sort object
    private Comparator<PriceTrendDto> buildTrendComparator(Sort sort) {
        Comparator<PriceTrendDto> comparator = null;

        for (Sort.Order order : sort) {
            Comparator<PriceTrendDto> currentComparator;
            switch (order.getProperty()) {
                case "price_change_percentage":
                    currentComparator = Comparator.comparing(PriceTrendDto::getPriceChangePercentage, Comparator.nullsLast(Comparator.naturalOrder()));
                    break;
                // Add cases for other sortable fields if needed (e.g., "market_name", "crop_variety_name")
                // case "market_name":
                //     currentComparator = Comparator.comparing(PriceTrendDto::getMarketName, Comparator.nullsLast(String::compareToIgnoreCase));
                //     break;
                default:
                    // Ignore unknown sort properties or throw exception
                    log.warn("Unsupported sort property requested for trends: {}", order.getProperty());
                    continue; // Skip this sort order
            }

            if (order.isDescending()) {
                currentComparator = currentComparator.reversed();
            }

            if (comparator == null) {
                comparator = currentComparator;
            } else {
                comparator = comparator.thenComparing(currentComparator);
            }
        }

        // Fallback comparator if no valid sort properties were found
        return comparator != null ? comparator : Comparator.comparing(PriceTrendDto::getCropVarietyName); // Default fallback sort
    }

    private int parsePeriod(String period) {
        if (period != null && period.toLowerCase().endsWith("d")) {
            try { return Integer.parseInt(period.substring(0, period.length() - 1)); }
            catch (NumberFormatException e) { return -1; }
        }
        return -1;
    }
}
