package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.AdminStatsDto;
import com.agritradeinsights.backend.dto.TimeSeriesDataPointDto;
import com.agritradeinsights.backend.entity.Role; // Import Role
import com.agritradeinsights.backend.entity.User; // Import User
import com.agritradeinsights.backend.entity.enums.ContentStatus; // Import ContentStatus
import com.agritradeinsights.backend.entity.enums.ERole;
import com.agritradeinsights.backend.entity.enums.RequestStatus;
import com.agritradeinsights.backend.repository.*; // Import all needed repositories
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit; // Import ChronoUnit
import java.util.EnumMap; // Use EnumMap for status/role counts
import java.util.HashMap; // Or HashMap
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors; // Import Collectors


@Service
@Transactional(readOnly = true) // Most operations are read-only
public class StatsServiceImpl implements StatsService {

    private static final Logger log = LoggerFactory.getLogger(StatsServiceImpl.class);

    // Inject all repositories needed for stats
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CropRepository cropRepository;
    private final CropVarietyRepository cropVarietyRepository;
    private final MarketRepository marketRepository;
    private final UnitRepository unitRepository;
    private final MarketDataRepository marketDataRepository;
    private final ContentInsightRepository contentInsightRepository;
    private final UserRequestRepository userRequestRepository; // Final field

    // --- Use Constructor Injection ---
    @Autowired // Optional on constructors with single constructor since Spring 4.3
    public StatsServiceImpl(UserRepository userRepository,
                            RoleRepository roleRepository,
                            CropRepository cropRepository,
                            CropVarietyRepository cropVarietyRepository,
                            MarketRepository marketRepository,
                            UnitRepository unitRepository,
                            MarketDataRepository marketDataRepository,
                            ContentInsightRepository contentInsightRepository,
                            UserRequestRepository userRequestRepository // Inject here
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.cropRepository = cropRepository;
        this.cropVarietyRepository = cropVarietyRepository;
        this.marketRepository = marketRepository;
        this.unitRepository = unitRepository;
        this.marketDataRepository = marketDataRepository;
        this.contentInsightRepository = contentInsightRepository;
        this.userRequestRepository = userRequestRepository; // Assign here
    }
    // Inject UserRequestRepository when available


    @Override
    public AdminStatsDto getAdminDashboardStats() {
        log.debug("Calculating admin dashboard statistics...");

        // --- User Stats ---
        long totalUsers = userRepository.count();
        // --- Use the OPTIMIZED helper method ---
        Map<String, Long> usersByRole = calculateUsersByRoleOptimized();
        Instant thirtyDaysAgo = Instant.now().minus(30, ChronoUnit.DAYS);
        long newUsersLast30Days = userRepository.countByCreatedAtAfter(thirtyDaysAgo);

        // --- Content Stats ---
        long totalCrops = cropRepository.count();
        long totalVarieties = cropVarietyRepository.count();
        long totalMarkets = marketRepository.count();
        long totalUnits = unitRepository.count();

        // --- Market Data Stats ---
        long marketDataEntriesTotal = marketDataRepository.count();
        Instant twentyFourHoursAgo = Instant.now().minus(24, ChronoUnit.HOURS);
        long marketDataEntriesLast24Hours = marketDataRepository.countByCreatedAtAfter(twentyFourHoursAgo); // Add countByCreatedAtAfter to repo

        // --- Content/Insight Stats ---
        long totalContentInsights = contentInsightRepository.count();
        Map<String, Long> contentInsightsByStatus = new HashMap<>(); // Use HashMap instead of EnumMap here
        for (ContentStatus status : ContentStatus.values()) {
            contentInsightsByStatus.put(status.name(), contentInsightRepository.countByStatus(status)); // Add countByStatus to repo
        }
        long pendingRequestsCount = userRequestRepository.countByStatus(RequestStatus.PENDING);
        long pendingActivationsCount = userRepository.countByEnabledFalse();


        // --- Build DTO ---
        AdminStatsDto stats = AdminStatsDto.builder()
                .totalUsers(totalUsers)
                .usersByRole(usersByRole)
                .newUsersLast30Days(newUsersLast30Days)
                .totalCrops(totalCrops)
                .totalVarieties(totalVarieties)
                .totalMarkets(totalMarkets)
                .totalUnits(totalUnits)
                .marketDataEntriesTotal(marketDataEntriesTotal)
                .marketDataEntriesLast24Hours(marketDataEntriesLast24Hours)
                .totalContentInsights(totalContentInsights)
                .contentInsightsByStatus(contentInsightsByStatus)
                .pendingRequests(pendingRequestsCount)
                .pendingActivations(pendingActivationsCount)
                // Add future stats here (e.g., pendingUserRequests)
                .build();

        log.debug("Admin dashboard statistics calculated.");
        return stats;
    }

    // Helper method to calculate users per role (example using iteration - optimize if needed)
    private Map<String, Long> calculateUsersByRoleOptimized() {
        List<Object[]> results = userRepository.countUsersByRole();
        // Convert the List<Object[]> to Map<String, Long>
        return results.stream()
                .collect(Collectors.toMap(
                        // Key: Cast the first element (ERole) to its String name
                        row -> ((ERole) row[0]).name(),
                        // Value: Cast the second element (count) to Long
                        row -> (Long) row[1]
                ));
    }


    @Override
    public List<TimeSeriesDataPointDto> getUserRegistrationTrend(String period, Instant startDate, Instant endDate) {
        // Validate period? ('day', 'week', 'month')
        String validPeriod = switch (period.toLowerCase()) {
            case "week", "month", "day" -> period.toLowerCase();
            default -> "day"; // Default to day if invalid
        };
        log.debug("Fetching user registration trend: period={}, start={}, end={}", validPeriod, startDate, endDate);
        List<Object[]> results = userRepository.countUsersGroupedByTimePeriod(validPeriod, startDate, endDate);
        return results.stream()
                .map(row -> new TimeSeriesDataPointDto((String) row[0], ((Number) row[1]).longValue())) // Map Object[] to DTO
                .collect(Collectors.toList());
    }

}
