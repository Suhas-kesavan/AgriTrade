package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.market.DemandSupplyInsightDto;
import com.agritradeinsights.backend.service.InsightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/insights")
public class InsightController {

    @Autowired
    private InsightService insightService;

    @GetMapping("/demand-supply")
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICER', 'TRADER')") // Example authorization
    public ResponseEntity<DemandSupplyInsightDto> getDemandSupplyInsight(
            @RequestParam Long varietyId,
            @RequestParam(required = false) String location, // Location might be optional
            @RequestParam("start_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("end_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        DemandSupplyInsightDto insight = insightService.getDemandSupplyInsight(varietyId, location, startDate, endDate);
        return ResponseEntity.ok(insight);
    }

    // Add endpoints for other insights
}
