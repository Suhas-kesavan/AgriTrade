package com.agritradeinsights.backend.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * DTO containing aggregated data for the Farmer's dashboard.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@Builder // Lombok Builder for easy construction in the service
public class FarmerDashboardDto {

    // Example fields - adjust based on actual frontend needs:

    // Alerts Summary
    private long activeAlertsCount;
    private List<AlertConfigurationDto> recentTriggeredAlerts; // Maybe last 3-5 triggered?

    // Market Trends (e.g., for crops they have alerts for)
    private List<PriceTrendDto> relevantPriceTrends; // List of trends for subscribed crops/markets

    // Recent Content (News/Insights relevant to them - maybe based on crop category?)
    private List<ContentInsightSummaryDto> recentRelevantContent; // A smaller DTO for content list

    // User Requests Summary
    private long openRequestsCount;
    private List<UserRequestDto> recentRequests; // Maybe last 3-5 requests

    // Add other relevant fields as needed
}
