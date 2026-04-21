package com.agritradeinsights.backend.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

/**
 * DTO containing aggregated data for the Regional Officer's dashboard.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@Builder
public class OfficerDashboardDto {

    private String officerRegion; // The region the officer is responsible for

    // Regional Market Data Summary
    private long marketDataEntriesTodayInRegion; // Count of new data points today
    private List<PriceTrendDto> regionalPriceTrends; // Top N trends within the officer's region

    // User Request Summary (within region?) - Needs more complex query
    private long pendingUserRequestsInRegion; // Count of PENDING requests from users in this region?

    // Content Summary
    private long publishedContentCount; // Total published content count (maybe filter by regional relevance later?)

    // User Summary (within region?)
    private long totalUsersInRegion; // Count of users (Farmers/Traders?) associated with this region?
    private long newUsersInRegionLast30Days;

    // Add other relevant fields as needed
}
