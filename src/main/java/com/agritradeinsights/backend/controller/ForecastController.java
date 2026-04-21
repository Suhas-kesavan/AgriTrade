package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.ForecastDto;
import com.agritradeinsights.backend.service.ForecastService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/forecasts")
public class ForecastController {

    @Autowired
    private ForecastService forecastService;

    // Example endpoint to trigger on-demand forecast generation/retrieval
    @GetMapping("/variety/{variety_id}/ondemand")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ForecastDto> getOnDemandForecast(
            @PathVariable("variety_id") Long varietyId,
            @RequestParam("target_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate targetDate,
            @RequestParam(required = false) String location // Pass location if relevant
    ) {
        // Call the main orchestration method in the service
        ForecastDto forecast = forecastService.getForecast(varietyId, targetDate, location);
        return ResponseEntity.ok(forecast);
    }

    // Keep the existing endpoint to retrieve already saved forecasts
    @GetMapping("/variety/{variety_id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<ForecastDto>> getSavedForecasts(
            @PathVariable("variety_id") Long varietyId,
            @RequestParam(value = "from_target_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromTargetDate) {
        List<ForecastDto> forecasts = forecastService.getForecastsForVariety(varietyId, fromTargetDate);
        return ResponseEntity.ok(forecasts);
    }

    // Endpoint to trigger forecast generation (Phase 4 - might be admin-only)
    // @PostMapping("/generate")
    // @PreAuthorize("hasRole('ADMIN')")
    // public ResponseEntity<?> triggerForecastGeneration() {
    //     forecastService.generateForecasts(); // Implement in service
    //     return ResponseEntity.accepted().body("Forecast generation triggered.");
    // }
}
