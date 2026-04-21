package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.MarketInfo;
import com.agritradeinsights.backend.dto.market.MarketDto;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import com.agritradeinsights.backend.service.MarketService;
import com.agritradeinsights.backend.service.UserService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for managing Market entities. Requires ADMIN role.
 */
@RestController
@RequestMapping("/api/markets") // Base path for markets
@PreAuthorize("hasRole('ADMIN')") // Secure all endpoints for Admin only
public class MarketController {

    private static final Logger log = LoggerFactory.getLogger(MarketController.class);

    @Autowired
    private MarketService marketService;
    @Autowired private UserService userService; // Needed for helper? Or move helper

    /**
     * Gets a paginated list of all markets. Supports pagination and sorting.
     * Example: GET /api/markets?page=0&size=15&sort=name,asc
     */
    @GetMapping
    public ResponseEntity<Page<MarketDto>> getAllMarkets(
        @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        log.info("Admin request received for market list: {}", pageable);
        Page<MarketDto> marketPage = marketService.getAllMarkets(pageable);
        return ResponseEntity.ok(marketPage);
    }

    /**
     * Gets a single market by its ID.
     * @param id The ID of the market.
     * @return The MarketDto or 404 Not Found.
     */
    @GetMapping("/{id}")
    public ResponseEntity<MarketDto> getMarketById(@PathVariable Long id) {
        log.info("Admin request received for market ID: {}", id);
        return marketService.getMarketById(id)
                            .map(ResponseEntity::ok)
                            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Creates a new market.
     * @param marketDto DTO containing market details (JSON expected in snake_case).
     * @return The created MarketDto (JSON returned in snake_case).
     */
    @PostMapping
    public ResponseEntity<MarketDto> createMarket(@Valid @RequestBody MarketDto marketDto) {
        log.info("Admin request received to create market: {}", marketDto.getName());
        MarketDto createdMarket = marketService.createMarket(marketDto);
        return new ResponseEntity<>(createdMarket, HttpStatus.CREATED);
    }

    /**
     * Updates an existing market by ID.
     * @param id The ID of the market to update.
     * @param marketDto DTO containing updated market details (JSON expected in snake_case).
     * @return The updated MarketDto (JSON returned in snake_case).
     */
    @PutMapping("/{id}")
    public ResponseEntity<MarketDto> updateMarket(
        @PathVariable Long id,
        @Valid @RequestBody MarketDto marketDto
    ) {
        log.info("Admin request received to update market ID: {}", id);
        MarketDto updatedMarket = marketService.updateMarket(id, marketDto);
        return ResponseEntity.ok(updatedMarket);
    }

    /**
     * Deletes a market by ID.
     * @param id The ID of the market to delete.
     * @return 204 No Content on success.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMarket(@PathVariable Long id) {
        log.info("Admin request received to delete market ID: {}", id);
        marketService.deleteMarket(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/list") // New endpoint path
    @PreAuthorize("isAuthenticated()") // Secure for any logged-in user
    public ResponseEntity<List<MarketDto>> getAllMarketsList() {
        log.info("Request received for market list");
        List<MarketDto> markets = marketService.getAllMarketsList();
        // Jackson handles snake_case JSON response
        return ResponseEntity.ok(markets);
    }

    @GetMapping("/local-list") // Changed from /list/local
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<MarketInfo>> getLocalMarketsList(
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        Long userId = getCurrentUserId();
        log.info("Request received for local market list for user ID: {} (Raw Pageable: {})", userId, pageable);
        Pageable mappedPageable = mapSortPropertiesToCamelCase(pageable);
        log.info("Mapped Pageable for Service: {}", mappedPageable);
        Page<MarketInfo> marketsPage = marketService.getLocalMarketsForUser(userId, mappedPageable);
        return ResponseEntity.ok(marketsPage);
    }


    // Helper method to get current user ID (copied from other controllers)
    private Long getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("Cannot determine current authenticated user.");
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetailsImpl) {
            return ((UserDetailsImpl) principal).getId();
        } else {
            log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
            throw new IllegalStateException("Unexpected principal type.");
        }
    }

    private Pageable mapSortPropertiesToCamelCase(Pageable pageable) {
        Sort originalSort = pageable.getSort();
        if (originalSort.isUnsorted()) {
            return pageable; // No sorting requested
        }

        List<Sort.Order> mappedOrders = originalSort.stream()
                .map(order -> {
                    String property = order.getProperty();
                    String mappedProperty = property; // Default to original

                    // Only convert if the property contains an underscore (likely snake_case)
                    if (property.contains("_")) {
                        try {
                            // Convert snake_case to camelCase
                            mappedProperty = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, property);
                            log.trace("Mapping sort property '{}' to '{}'", property, mappedProperty);
                        } catch (Exception e) {
                            log.warn("Could not convert sort property '{}' from snake_case to camelCase: {}", property, e.getMessage());
                            mappedProperty = property; // Fallback to original on error
                        }
                    } else {
                        // Assume property is already camelCase (e.g., from @PageableDefault)
                        log.trace("Sort property '{}' assumed to be camelCase, no mapping applied.", property);
                    }
                    // Return new Order object with potentially mapped property name
                    return order.isAscending() ? Sort.Order.asc(mappedProperty) : Sort.Order.desc(mappedProperty);
                })
                .collect(Collectors.toList());

        Sort mappedSort = Sort.by(mappedOrders);

        // Create new PageRequest with original page/size but mapped sort
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), mappedSort);
    }

}
