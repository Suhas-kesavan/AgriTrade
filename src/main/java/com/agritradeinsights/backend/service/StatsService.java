package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.AdminStatsDto;
import com.agritradeinsights.backend.dto.TimeSeriesDataPointDto;

import java.time.Instant;
import java.util.List;

/**
 * Service interface for calculating and retrieving application statistics.
 */
public interface StatsService {

    /**
     * Gathers various statistics across the application for the admin dashboard.
     * @return An AdminStatsDto containing the calculated statistics.
     */
    AdminStatsDto getAdminDashboardStats();
    List<TimeSeriesDataPointDto> getUserRegistrationTrend(String period, Instant startDate, Instant endDate);

}
