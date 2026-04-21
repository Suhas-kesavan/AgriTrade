package com.agritradeinsights.backend.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * DTO containing aggregated data for the Trader's dashboard.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@Builder
public class TraderDashboardDto {

    // Key market trends (e.g., for major commodities or pre-defined markets)
    private List<PriceTrendDto> keyPriceTrends;

    // Latest relevant news or insights
    private List<ContentInsightSummaryDto> latestMarketNews;

    // Trader's own alert count (if they can create alerts)
    private long activeAlertsCount;

    // Future: Could include watchlist summaries, portfolio performance, etc.

}
