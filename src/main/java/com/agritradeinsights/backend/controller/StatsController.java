package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.AdminActivityDto;
import com.agritradeinsights.backend.dto.AdminStatsDto;
import com.agritradeinsights.backend.dto.TimeSeriesDataPointDto;
import com.agritradeinsights.backend.service.ActivityService;
import com.agritradeinsights.backend.service.StatsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * REST Controller for retrieving application statistics (Admin access).
 */
@RestController
@RequestMapping("/api/admin/stats") // Base path for admin stats
@PreAuthorize("hasRole('ADMIN')")   // Secure for Admin only
public class StatsController {

    private static final Logger log = LoggerFactory.getLogger(StatsController.class);

    @Autowired
    private StatsService statsService;
    @Autowired
    private ActivityService activityService; // Inject new service

    @GetMapping("/activity/recent")
    public ResponseEntity<List<AdminActivityDto>> getRecentActivity(@RequestParam(name = "limit", defaultValue = "10") int limit) {
        if (limit <= 0) limit = 10; // Ensure positive limit
        log.info("Admin request received for recent activity (limit={})", limit);
        List<AdminActivityDto> activities = activityService.getRecentAdminActivities(limit);
        return ResponseEntity.ok(activities); // Jackson handles snake_case
    }

    /**
     * Gets aggregated statistics for the admin dashboard.
     *
     * @return AdminStatsDto containing various counts and aggregations.
     */
    @GetMapping
    public ResponseEntity<AdminStatsDto> getAdminStats() {
        log.info("Admin request received for dashboard statistics");
        AdminStatsDto stats = statsService.getAdminDashboardStats();
        // Response DTO uses camelCase, Jackson converts to snake_case JSON
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/user-registration-trend")
    public ResponseEntity<List<TimeSeriesDataPointDto>> getUserRegistrationTrend(
            @RequestParam(name = "period", defaultValue = "day") String period, // 'day', 'week', 'month'
            @RequestParam(name = "start_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startDate,
            @RequestParam(name = "end_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endDate
    ) {
        log.info("Admin request received for user registration trend: period={}, start={}, end={}", period, startDate, endDate);
        // TODO: Add validation for date range, period value
        List<TimeSeriesDataPointDto> trendData = statsService.getUserRegistrationTrend(period, startDate, endDate);
        return ResponseEntity.ok(trendData); // Jackson handles snake_case
    }
}
