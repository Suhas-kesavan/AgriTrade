package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.market.MarketDataCreateDto;
import com.agritradeinsights.backend.dto.market.MarketDataDto;
import com.agritradeinsights.backend.dto.market.MarketDataFilterDto;
import com.agritradeinsights.backend.dto.market.MarketDataUpdateDto;
import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.entity.enums.Season; // <<< NEW: Import Season enum
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import com.agritradeinsights.backend.service.MarketDataService;
import com.google.common.base.CaseFormat;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/market-data")
public class MarketDataController {

    private static final Logger log = LoggerFactory.getLogger(MarketDataController.class);

    @Autowired
    private MarketDataService marketDataService;

    // --- Admin Endpoints ---
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<MarketDataDto>> getFilteredMarketDataAdmin(
            @RequestParam(name = "crop_variety_id", required = false) Long cropVarietyId,
            @RequestParam(name = "market_id", required = false) Long marketId,
            @RequestParam(name = "unit_id", required = false) Long unitId, // Unit for volume/production
            @RequestParam(name = "data_type", required = false) MarketDataType dataType,
            @RequestParam(name = "start_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "end_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "source", required = false) String source, // e.g., "Yield CSV Import", "Forecasted Price Data"
            // <<< NEW FILTER PARAMETERS >>>
            @RequestParam(name = "crop_year", required = false) Integer cropYear,
            @RequestParam(name = "season", required = false) Season season, // Use the Season enum
            @RequestParam(name = "area_unit_id", required = false) Long areaUnitId,
            // You could also add filters for area_min, area_max, actual_yield_min, actual_yield_max if needed
            @PageableDefault(size = 20, sort = "date", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("Admin request: Filtered market data. Page: {}, Size: {}, Sort: {}. Filters: cropVarietyId={}, marketId={}, unitId={}, dataType={}, startDate={}, endDate={}, source={}, cropYear={}, season={}, areaUnitId={}",
                pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort(),
                cropVarietyId, marketId, unitId, dataType, startDate, endDate, source, cropYear, season, areaUnitId);

        MarketDataFilterDto filter = new MarketDataFilterDto();
        filter.setCropVarietyId(cropVarietyId);
        filter.setMarketId(marketId);
        filter.setUnitId(unitId); // This is for the main 'unit' (production/volume unit)
        filter.setDataType(dataType);
        filter.setStartDate(startDate);
        filter.setEndDate(endDate);
        filter.setSource(source);
        // <<< SET NEW FILTERS IN DTO (Assuming MarketDataFilterDto is updated) >>>
        filter.setCropYear(cropYear);
        filter.setSeason(season);
        filter.setAreaUnitId(areaUnitId);
        // filter.setMinArea(minArea); // etc.

        Page<MarketDataDto> dataPage = marketDataService.findFiltered(filter, mapSortPropertiesToCamelCase(pageable)); // Apply mapping here too
        return ResponseEntity.ok(dataPage);
    }

    // GET BY ID - No changes needed in signature, but returned MarketDataDto should contain new fields
    @GetMapping({"/{id}/admin", "/{id}"})
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MarketDataDto> getMarketDataByIdAdmin(@PathVariable Long id) {
        log.info("Admin request: Get market data by ID: {}", id);
        return marketDataService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // CREATE - No changes needed in signature if MarketDataCreateDto includes new fields
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MarketDataDto> createMarketData(
            @Valid @RequestBody MarketDataCreateDto createDto
    ) {
        log.info("Admin request: Create market data: {}", createDto);
        MarketDataDto createdData = marketDataService.create(createDto);
        return new ResponseEntity<>(createdData, HttpStatus.CREATED);
    }

    // UPDATE - No changes needed in signature if MarketDataUpdateDto includes new fields
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MarketDataDto> updateMarketData(
            @PathVariable Long id,
            @Valid @RequestBody MarketDataUpdateDto updateDto
    ) {
        log.info("Admin request: Update market data ID: {}", id);
        MarketDataDto updatedData = marketDataService.update(id, updateDto);
        return ResponseEntity.ok(updatedData);
    }

    // DELETE - No changes needed
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteMarketData(@PathVariable Long id) {
        log.info("Admin request: Delete market data ID: {}", id);
        marketDataService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // --- Public Read Endpoints ---
    // These will also benefit from MarketDataDto having new fields if you want to display them.
    @GetMapping("/variety/{variety_id}")
    public ResponseEntity<Page<MarketDataDto>> getPublicMarketDataForVariety(
            @PathVariable("variety_id") Long varietyId,
            @RequestParam("start_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam("end_date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "data_type", required = false) MarketDataType dataType,
            // <<< NEW: Allow filtering by season or crop_year publicly if desired >>>
            @RequestParam(name = "season", required = false) Season season,
            @RequestParam(name = "crop_year", required = false) Integer cropYear,
            @PageableDefault(size = 100, sort = "date", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        log.info("Public request: Market data for varietyId={}, startDate={}, endDate={}, dataType={}, season={}, cropYear={}",
                varietyId, startDate, endDate, dataType, season, cropYear);

        MarketDataFilterDto filter = new MarketDataFilterDto();
        filter.setCropVarietyId(varietyId);
        filter.setStartDate(startDate);
        filter.setEndDate(endDate);
        filter.setDataType(dataType);
        // <<< SET NEW FILTERS IN DTO (Assuming MarketDataFilterDto is updated) >>>
        filter.setSeason(season);
        filter.setCropYear(cropYear);

        Page<MarketDataDto> dataPage = marketDataService.findFiltered(filter, mapSortPropertiesToCamelCase(pageable)); // Apply mapping here
        return ResponseEntity.ok(dataPage);
    }

    @GetMapping("/latest")
    public ResponseEntity<List<MarketDataDto>> getLatestPrices() {
        log.info("Request received for latest prices");
        List<MarketDataDto> latestPrices = marketDataService.getLatestPrices();
        return ResponseEntity.ok(latestPrices);
    }

    @GetMapping("/local")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<MarketDataDto>> getLocalMarketPrices(
            @RequestParam(name = "crop_variety_id", required = false) Long cropVarietyId,
            @RequestParam(name = "market_id", required = false) Long marketId,
            @RequestParam(name = "start_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "end_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(name = "source", required = false) String source,
            // <<< NEW: Potentially filter local data by season or crop_year too >>>
            @RequestParam(name = "season", required = false) Season season,
            @RequestParam(name = "crop_year", required = false) Integer cropYear,
            @PageableDefault(size = 20, sort = "date", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Long currentUserId = getCurrentUserId();
        log.info("Request for local market prices: userId={}, filters=[varietyId={}, marketId={}, startDate={}, endDate={}, source={}, season={}, cropYear={}]",
                currentUserId, cropVarietyId, marketId, startDate, endDate, source, season, cropYear);

        MarketDataFilterDto filter = new MarketDataFilterDto();
        filter.setCropVarietyId(cropVarietyId);
        filter.setMarketId(marketId);
        filter.setStartDate(startDate);
        filter.setEndDate(endDate);
        filter.setSource(source);
        // <<< SET NEW FILTERS IN DTO (Assuming MarketDataFilterDto is updated) >>>
        filter.setSeason(season);
        filter.setCropYear(cropYear);
        // dataType is typically handled by the service method for local *price* data.

        Page<MarketDataDto> dataPage = marketDataService.findLocalPriceData(currentUserId, filter, mapSortPropertiesToCamelCase(pageable));
        return ResponseEntity.ok(dataPage);
    }

    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("User not authenticated.");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetailsImpl) {
            return ((UserDetailsImpl) principal).getId();
        } else {
            log.error("Principal is not UserDetailsImpl: {}", principal.getClass().getName());
            throw new IllegalStateException("Unexpected principal type.");
        }
    }

    private Pageable mapSortPropertiesToCamelCase(Pageable pageable) {
        Sort originalSort = pageable.getSort();
        if (originalSort.isUnsorted()) return pageable;
        List<Sort.Order> mappedOrders = originalSort.stream()
                .map(order -> {
                    String property = order.getProperty();
                    String mappedProperty = property;
                    // Add new snake_case properties here if they need mapping for sorting
                    // e.g., crop_year -> cropYear, actual_yield -> actualYield
                    // However, the current CaseFormat logic should handle most.
                    // Explicitly map if CaseFormat doesn't cover a specific case or if properties are complex.
                    List<String> snakeCaseSortable = List.of("crop_year", "actual_yield", "area_unit_id", "crop_variety_id", "market_id", "unit_id");

                    if (snakeCaseSortable.contains(property) || property.contains("_")) { // Check if it's in our list or generic snake
                        try {
                            mappedProperty = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, property);
                        } catch (Exception e) {
                            log.warn("Could not convert sort property '{}' to camelCase: {}", property, e.getMessage());
                            // Fallback to original property if conversion fails
                        }
                    }
                    return order.isAscending() ? Sort.Order.asc(mappedProperty) : Sort.Order.desc(mappedProperty);
                })
                .collect(Collectors.toList());
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(mappedOrders));
    }
}
