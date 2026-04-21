package com.agritradeinsights.backend.dto;

import lombok.Builder; // Using Builder pattern can be convenient here
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

/**
 * DTO containing aggregated statistics for the Admin Dashboard.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@Builder // Lombok Builder pattern for easier construction
public class AdminStatsDto {

    // User Stats
    private long totalUsers;
    private Map<String, Long> usersByRole; // e.g., {"ROLE_FARMER": 50, "ROLE_ADMIN": 2}
    private long newUsersLast30Days;

    // Content Stats
    private long totalCrops;
    private long totalVarieties;
    private long totalMarkets;
    private long totalUnits;

    // Market Data Stats
    private long marketDataEntriesTotal;
    private long marketDataEntriesLast24Hours;

    // Content/Insight Stats
    private long totalContentInsights;
    private Map<String, Long> contentInsightsByStatus; // e.g., {"DRAFT": 5, "PUBLISHED": 20}

    private long pendingRequests; // Count of UserRequests with PENDING status
    private long pendingActivations; // Optional: If you have user activation status

    // Add more stats as needed based on requirements (e.g., pending user requests when implemented)

}
