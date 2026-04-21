package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.*;
import com.agritradeinsights.backend.entity.AlertConfiguration;
import com.agritradeinsights.backend.entity.Market;
import com.agritradeinsights.backend.entity.MarketData;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.enums.ContentStatus;
import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.entity.enums.RequestStatus;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.mapper.AlertConfigurationMapper;
import com.agritradeinsights.backend.mapper.ContentInsightMapper;
import com.agritradeinsights.backend.mapper.MarketDataMapper;
import com.agritradeinsights.backend.mapper.UserRequestMapper;
import com.agritradeinsights.backend.repository.*;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true) // Service is mostly read-only for dashboard data
public class DashboardServiceImpl implements DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardServiceImpl.class);

    // --- Constants ---
    private static final int MAX_HISTORY_DAYS = 90; // History needed for trend calculation
    private static final int[] TREND_PERIODS = {7, 30, 90}; // Days for trend calculation
    private static final int RECENT_ALERTS_LIMIT = 5;
    private static final int RECENT_CONTENT_LIMIT = 5;
    private static final int RECENT_REQUESTS_LIMIT = 3;
    private static final int MAX_TRENDS_TO_FETCH = 5; // Limit how many trends we try to calculate
    private static final List<Map.Entry<Long, Long>> KEY_TREND_COMBOS = List.of(Map.entry(1L, 1L), // Durum Wheat in Bengaluru
            Map.entry(2L, 2L), // Common Wheat in Mumbai
            Map.entry(3L, 1L), // Basmati Rice in Bengaluru
            Map.entry(4L, 3L)  // Jasmine Rice in Delhi
            // Add more key combinations as needed
    );
    // --- Dependencies ---
    @Autowired
    private AlertConfigurationRepository alertRepository;
    @Autowired
    private AlertConfigurationMapper alertMapper;
    @Autowired
    private UserRequestRepository userRequestRepository;
    @Autowired
    private UserRequestMapper userRequestMapper;
    @Autowired
    private ContentInsightRepository contentInsightRepository;
    @Autowired
    private ContentInsightMapper contentInsightMapper; // Ensure mapper has toSummaryDto
    @Autowired
    private TrendService trendService;
    @Autowired
    private UserRepository userRepository; // Needed for helper
    @Autowired
    private MarketDataRepository marketDataRepository;
    @Autowired
    private MarketRepository marketRepository; // Needed for officer dashboard
    @Autowired private MarketDataMapper marketDataMapper; // Ensure injected


    @Override
    public FarmerDashboardDto getFarmerDashboardData(Long userId) {
        log.info("Fetching dashboard data for farmer ID: {}", userId);

        // 1. Alert Data
        long activeAlertsCount = fetchActiveAlertsCount(userId);
        List<AlertConfigurationDto> recentTriggeredAlerts = fetchRecentTriggeredAlerts(userId);

        // 2. Relevant Price Trends (Based on Active Alerts)
        List<PriceTrendDto> relevantPriceTrends = fetchRelevantTrends(userId);

        // 3. Recent Content (News/Insights)
        List<ContentInsightSummaryDto> recentRelevantContent = fetchRecentContent();

        // 4. User Requests Data
        long openRequestsCount = fetchOpenRequestsCount(userId);
        List<UserRequestDto> recentRequests = fetchRecentRequests(userId);

        // Build the final DTO
        return FarmerDashboardDto.builder().activeAlertsCount(activeAlertsCount).recentTriggeredAlerts(recentTriggeredAlerts).relevantPriceTrends(relevantPriceTrends).recentRelevantContent(recentRelevantContent).openRequestsCount(openRequestsCount).recentRequests(recentRequests).build();
    }

    // --- Helper Methods for Data Fetching ---

    private long fetchActiveAlertsCount(Long userId) {
        try {
            return alertRepository.countByUserIdAndIsActive(userId, true);
        } catch (Exception e) {
            log.error("Error fetching active alerts count for user {}: {}", userId, e.getMessage());
            return 0;
        }
    }

    private List<AlertConfigurationDto> fetchRecentTriggeredAlerts(Long userId) {
        try {
            Pageable recentAlertsPageable = PageRequest.of(0, RECENT_ALERTS_LIMIT, Sort.by(Sort.Direction.DESC, "lastTriggeredAt"));
            return alertRepository.findByUserIdAndLastTriggeredAtNotNull(userId, recentAlertsPageable).stream().map(alertMapper::toDto).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Error fetching recent triggered alerts for user {}: {}", userId, e.getMessage());
            return Collections.emptyList();
        }
    }


    private List<PriceTrendDto> fetchRelevantTrends(Long userId) {
        log.debug("Fetching relevant trends for user ID: {}", userId);
        List<PriceTrendDto> allCalculatedTrends = new ArrayList<>();
        try {
            // 1. Get active alerts for the user
            List<AlertConfiguration> userActiveAlerts = alertRepository.findByUserIdAndIsActive(userId, true);
            if (userActiveAlerts.isEmpty()) {
                log.debug("User {} has no active alerts, skipping trend calculation.", userId);
                return Collections.emptyList();
            }

            // 2. Extract UNIQUE non-null cropVarietyId and marketId combinations from alerts
            // Use a Map to easily group data later
            Map<Long, Set<Long>> varietyToMarketIds = new HashMap<>();
            for (AlertConfiguration alert : userActiveAlerts) {
                // Only consider alerts with a specific market for this optimized query
                if (alert.getMarket() != null && alert.getCropVariety() != null) {
                    varietyToMarketIds.computeIfAbsent(alert.getCropVariety().getId(), k -> new HashSet<>()).add(alert.getMarket().getId());
                }
                // TODO: Decide how to handle alerts with market=null (e.g., fetch trends for top N markets for that crop?)
            }

            if (varietyToMarketIds.isEmpty()) {
                log.debug("No active alerts with specific markets found for user {}.", userId);
                return Collections.emptyList();
            }

            // 3. Prepare lists of IDs for the batch query
            Set<Long> relevantVarietyIds = varietyToMarketIds.keySet();
            Set<Long> relevantMarketIds = varietyToMarketIds.values().stream().flatMap(Set::stream).collect(Collectors.toSet());

            // 4. Batch fetch historical data using the new repository method
            LocalDate endDate = LocalDate.now();
            LocalDate startDate = endDate.minusDays(MAX_HISTORY_DAYS); // Use constant
            log.debug("Batch fetching price data for varieties {} and markets {} between {} and {}", relevantVarietyIds, relevantMarketIds, startDate, endDate);

            List<MarketData> historicalData = marketDataRepository.findPriceDataForCombinations(relevantVarietyIds, relevantMarketIds, startDate, endDate, MarketDataType.PRICE);

            log.debug("Fetched {} historical data points.", historicalData.size());

            // 5. Group fetched data by combo ("varietyId-marketId") for efficient processing
            Map<String, List<MarketData>> groupedData = historicalData.stream().filter(md -> md.getCropVariety() != null && md.getMarket() != null) // Ensure relationships loaded
                    .collect(Collectors.groupingBy(md -> md.getCropVariety().getId() + "-" + md.getMarket().getId()));

            // 6. Iterate through the *alerted* combos and calculate trends using the grouped data
            int combosProcessed = 0;
            for (Map.Entry<Long, Set<Long>> entry : varietyToMarketIds.entrySet()) {
                Long varietyId = entry.getKey();
                for (Long marketId : entry.getValue()) {
                    if (combosProcessed >= MAX_TRENDS_TO_FETCH) break; // Limit combos processed

                    String comboKey = varietyId + "-" + marketId;
                    List<MarketData> comboData = groupedData.getOrDefault(comboKey, Collections.emptyList());

                    if (!comboData.isEmpty()) {
                        try {
                            // Calculate trends using the fetched data (can be done here or in TrendService)
                            // Let's keep calculation logic in TrendService for separation
                            // We might need a TrendService method accepting pre-fetched data
                            // Or pass the full map and keys to TrendService
                            List<PriceTrendDto> trendsForCombo = calculateTrendsForCombo(varietyId, marketId, comboData);
                            allCalculatedTrends.addAll(trendsForCombo);
                            combosProcessed++;
                        } catch (Exception e) {
                            log.error("Error calculating trends from fetched data for variety {} market {}: {}", varietyId, marketId, e.getMessage());
                        }
                    } else {
                        log.debug("No historical data found in fetched batch for combo key {}", comboKey);
                    }
                }
                if (combosProcessed >= MAX_TRENDS_TO_FETCH) break;
            }

            // Optional: Sort final list if needed (e.g., by % change)
            allCalculatedTrends.sort(Comparator.comparing(PriceTrendDto::getPriceChangePercentage, Comparator.nullsLast(Comparator.naturalOrder())).reversed()); // Example sort: highest % change first

            // Limit total number of DTOs returned
            return allCalculatedTrends.stream().limit(MAX_TRENDS_TO_FETCH * 3) // Max combos * number of periods
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Error fetching relevant price trends for user {}: {}", userId, e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<PriceTrendDto> calculateTrendsForCombo(Long cropVarietyId, Long marketId, List<MarketData> historicalData) {
        if (historicalData.isEmpty()) {
            return Collections.emptyList();
        }
        // Ensure data is sorted by date ascending for calculations
        historicalData.sort(Comparator.comparing(MarketData::getDate));

        // Fetch names needed for DTO (can be optimized by getting from the first data point if fetched eagerly)
        String varietyName = historicalData.get(0).getCropVariety().getName();
        String marketName = historicalData.get(0).getMarket().getName();

        List<PriceTrendDto> trends = new ArrayList<>();
        LocalDate endDate = historicalData.get(historicalData.size() - 1).getDate(); // Use latest date from data

        for (int period : TREND_PERIODS) { // Use constant TREND_PERIODS = {7, 30, 90}
            PriceTrendDto trendDto = new PriceTrendDto();
            trendDto.setCropVarietyId(cropVarietyId);
            trendDto.setCropVarietyName(varietyName);
            trendDto.setMarketId(marketId);
            trendDto.setMarketName(marketName);
            trendDto.setPeriod(period + "d");

            // Filter for the specific period
            List<MarketData> periodData = historicalData.stream().filter(d -> !d.getDate().isBefore(endDate.minusDays(period - 1))) // -1 because date range is inclusive
                    .toList(); // Already sorted asc

            trendDto.setDataPoints(periodData.size());

            // Calculate Percentage Change
            if (periodData.size() >= 2) {
                BigDecimal startPrice = periodData.get(0).getPrice(); // First price in period
                BigDecimal endPrice = periodData.get(periodData.size() - 1).getPrice(); // Last price in period
                if (startPrice != null && startPrice.compareTo(BigDecimal.ZERO) != 0) {
                    BigDecimal change = endPrice.subtract(startPrice);
                    BigDecimal percentageChange = change.multiply(BigDecimal.valueOf(100)).divide(startPrice, 2, RoundingMode.HALF_UP);
                    trendDto.setPriceChangePercentage(percentageChange);
                }
            }

            // Calculate Moving Average
            List<BigDecimal> pricesForAvg = periodData.stream().map(MarketData::getPrice).filter(Objects::nonNull).collect(Collectors.toList());
            if (!pricesForAvg.isEmpty()) {
                BigDecimal sum = pricesForAvg.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal movingAverage = sum.divide(BigDecimal.valueOf(pricesForAvg.size()), 2, RoundingMode.HALF_UP);
                trendDto.setMovingAverage(movingAverage);
            }

            if (trendDto.getPriceChangePercentage() != null || trendDto.getMovingAverage() != null) {
                trends.add(trendDto);
            }
        }
        return trends;
    }


    private List<ContentInsightSummaryDto> fetchRecentContent() {
        try {
            Pageable recentContentPageable = PageRequest.of(0, RECENT_CONTENT_LIMIT, Sort.by(Sort.Direction.DESC, "publishedDate"));
            return contentInsightRepository.findByStatus(ContentStatus.PUBLISHED, recentContentPageable).stream()
                    // Use the mapper method now
                    .map(contentInsightMapper::toSummaryDto).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Error fetching recent content: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private long fetchOpenRequestsCount(Long userId) {
        try {
            return userRequestRepository.countByUserIdAndStatusIn(userId, List.of(RequestStatus.PENDING, RequestStatus.IN_PROGRESS));
        } catch (Exception e) {
            log.error("Error fetching open requests count for user {}: {}", userId, e.getMessage());
            return 0;
        }
    }

    private List<UserRequestDto> fetchRecentRequests(Long userId) {
        try {
            Pageable recentRequestsPageable = PageRequest.of(0, RECENT_REQUESTS_LIMIT, Sort.by(Sort.Direction.DESC, "submittedDate"));
            return userRequestRepository.findByUserId(userId, recentRequestsPageable).stream().map(userRequestMapper::toDto).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Error fetching recent requests for user {}: {}", userId, e.getMessage());
            return Collections.emptyList();
        }
    }

    // Helper to get current user ID (should be identical to the one in other services)
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("Cannot determine current authenticated user.");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetailsImpl) {
            return ((UserDetailsImpl) principal).getId();
        } else {
            log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
            throw new IllegalStateException("Unexpected principal type in security context.");
        }
    }

    @Override
    public OfficerDashboardDto getOfficerDashboardData(Long userId) {
        log.info("Fetching dashboard data for officer ID: {}", userId);

        // 1. Get Officer's Region
        User officer = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User (Officer)", "id", userId));
        String region = officer.getRegion();
        if (region == null || region.isBlank()) {
            log.warn("Officer user ID {} does not have an assigned region. Returning empty data.", userId);
            // Return empty or default DTO if region is missing
            return OfficerDashboardDto.builder().officerRegion("N/A").build();
        }
        log.debug("Officer region identified as: {}", region);


        // 2. Regional Market Data Summary
        Instant startOfDay = LocalDate.now().atStartOfDay().toInstant(ZoneOffset.UTC); // Adjust ZoneOffset if needed
        long marketDataEntriesToday = marketDataRepository.countByMarketRegionAndCreatedAtAfter(region, startOfDay); // Requires new repo method

        // Get top N trends for markets within the officer's region
        List<Market> regionalMarkets = marketRepository.findByRegion(region); // Requires new repo method
        List<PriceTrendDto> regionalPriceTrends = new ArrayList<>();
        int trendsFetched = 0;
        for (Market market : regionalMarkets) {
            if (trendsFetched >= MAX_TRENDS_TO_FETCH) break; // Use constant from Farmer logic
            // Fetch trends for major crops in this market? Needs more complex logic.
            // Simplification: Fetch trends for *any* crop in this market (limit results)
            // This requires TrendService enhancement or a different approach.
            // Placeholder: Fetch trends for a specific crop (e.g., ID 1) in this market
            try {
                // Assuming Crop ID 1 exists for demo purposes
                regionalPriceTrends.addAll(trendService.calculatePriceTrends(1L, market.getId()));
                trendsFetched++;
            } catch (Exception e) {
                log.warn("Could not calculate trends for dashboard (Officer): Market ID {}, Error: {}", market.getId(), e.getMessage());
            }
        }
        // Limit/sort final list if needed
        regionalPriceTrends = regionalPriceTrends.stream().limit(MAX_TRENDS_TO_FETCH * 3).collect(Collectors.toList());


        // 3. User Request Summary (Region-specific - COMPLEX)
        // Requires joining UserRequest -> User -> check region. Best done with @Query or Specification.
        // Placeholder implementation - assuming repository method exists:
        long pendingUserRequestsInRegion = userRequestRepository.countByStatusAndUserRegion(RequestStatus.PENDING, region); // Requires new repo method


        // 4. Content Summary
        // For now, just total published count. Regional filtering could be added later.
        long publishedContentCount = contentInsightRepository.countByStatus(ContentStatus.PUBLISHED);


        // 5. User Summary (Region-specific)
        long totalUsersInRegion = userRepository.countByRegion(region); // Requires new repo method
        Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);
        long newUsersInRegionLast30Days = userRepository.countByRegionAndCreatedAtAfter(region, thirtyDaysAgo); // Requires new repo method


        // Build the DTO
        return OfficerDashboardDto.builder().officerRegion(region).marketDataEntriesTodayInRegion(marketDataEntriesToday).regionalPriceTrends(regionalPriceTrends).pendingUserRequestsInRegion(pendingUserRequestsInRegion).publishedContentCount(publishedContentCount).totalUsersInRegion(totalUsersInRegion).newUsersInRegionLast30Days(newUsersInRegionLast30Days).build();
    }

    @Override
    public TraderDashboardDto getTraderDashboardData(Long userId) {
        log.info("Fetching dashboard data for trader ID: {}", userId);

        // 1. Key Price Trends
        // Fetch trends for predefined key crop/market combinations
        List<PriceTrendDto> keyPriceTrends = new ArrayList<>();
        int trendsFetched = 0;
        for (Map.Entry<Long, Long> combo : KEY_TREND_COMBOS) {
            if (trendsFetched >= MAX_TRENDS_TO_FETCH) break; // Use constant limit
            try {
                keyPriceTrends.addAll(trendService.calculatePriceTrends(combo.getKey(), combo.getValue()));
                trendsFetched++;
            } catch (Exception e) {
                log.warn("Could not calculate trends for dashboard (Trader): Combo {}, Error: {}", combo, e.getMessage());
            }
        }
        // Limit total results if needed
        keyPriceTrends = keyPriceTrends.stream().limit(MAX_TRENDS_TO_FETCH * 3).collect(Collectors.toList());


        // 2. Latest Market News/Insights
        // Strategy: Fetch latest 5 published News or Insights
        List<ContentInsightSummaryDto> latestMarketNews = fetchRecentContent(); // Reuse helper


        // 3. Active Alert Count (Reuse helper from Farmer logic)
        long activeAlertsCount = fetchActiveAlertsCount(userId);


        // Build the DTO
        return TraderDashboardDto.builder().keyPriceTrends(keyPriceTrends).latestMarketNews(latestMarketNews).activeAlertsCount(activeAlertsCount).build();
    }

    @Override
    public List<LocalPriceDto> getFarmerLocalPrices(Long userId, int limit) {
        log.debug("Fetching local prices for farmer ID: {}, limit: {}", userId, limit);

        // 1. Get Farmer's Region
        User farmer = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User (Farmer)", "id", userId));
        String region = farmer.getRegion();

        if (region == null || region.isBlank()) {
            log.warn("Farmer user ID {} does not have an assigned region. Cannot fetch local prices.", userId);
            return Collections.emptyList(); // Return empty if no region
        }

        // 2. Create Pageable for fetching latest N items sorted by date
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "date"));

        // 3. Fetch data from repository
        List<MarketData> latestPrices = marketDataRepository.findLatestPricesByMarketRegion(
                region, MarketDataType.PRICE, pageable
        );

        // 4. Map to DTO
        return marketDataMapper.toLocalPriceDtoList(latestPrices);
    }

}
