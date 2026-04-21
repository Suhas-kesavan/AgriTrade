package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.CropVarietyInfo;
import com.agritradeinsights.backend.dto.crops.CropCreateRequest;
import com.agritradeinsights.backend.dto.crops.CropDto;
import com.agritradeinsights.backend.dto.crops.CropVarietyDto;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import com.agritradeinsights.backend.service.CropService;
import com.google.common.base.CaseFormat;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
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

@RestController
@RequestMapping("/api/crops")
public class CropController {

    private static final Logger log = LoggerFactory.getLogger(CropController.class);

    @Autowired
    private CropService cropService;

    @GetMapping
    @PreAuthorize("isAuthenticated()") // Any logged-in user can view crops
    public ResponseEntity<List<CropDto>> getAllCrops() {
        List<CropDto> crops = cropService.getAllCrops();
        return ResponseEntity.ok(crops);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CropDto> getCropById(@PathVariable Long id) {
        CropDto crop = cropService.getCropById(id);
        return ResponseEntity.ok(crop);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OFFICER')") // Only Admin/Officer can add crops
    public ResponseEntity<CropDto> createCrop(@Valid @RequestBody CropCreateRequest cropRequest) {
        CropDto createdCrop = cropService.createCrop(cropRequest);
        return new ResponseEntity<>(createdCrop, HttpStatus.CREATED);
    }

    @GetMapping("/{crop_id}/varieties")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CropVarietyDto>> getVarietiesForCrop(@PathVariable("crop_id") Long cropId) {
        List<CropVarietyDto> varieties = cropService.getVarietiesForCrop(cropId);
        return ResponseEntity.ok(varieties);
    }

    // Add endpoints for creating/updating/deleting crops and varieties as needed
    // Remember to add appropriate @PreAuthorize annotations

    @GetMapping("/varieties/list") // New endpoint path
    @PreAuthorize("isAuthenticated()") // Secure for any logged-in user
    public ResponseEntity<List<CropVarietyDto>> getAllVarietiesList() {
        log.info("Request received for crop variety list");
        List<CropVarietyDto> varieties = cropService.getAllVarietiesList();
        // Jackson handles snake_case JSON response
        return ResponseEntity.ok(varieties);
    }

    @GetMapping("/varieties/local-list") // Changed from /varieties/list/local
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<CropVarietyInfo>> getLocalVarietiesList(@PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        Long userId = getCurrentUserId();
        log.info("Request received for local crop variety list for user ID: {} (Raw Pageable: {})", userId, pageable);
        Pageable mappedPageable = mapSortPropertiesToCamelCase(pageable);
        log.info("Mapped Pageable for Service: {}", mappedPageable);
        Page<CropVarietyInfo> varietiesPage = cropService.getLocalVarietiesForUser(userId, mappedPageable);
        return ResponseEntity.ok(varietiesPage);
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

    @GetMapping ("/varieties/{cropVarietyId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<CropVarietyDto> getCropVarietyById(@PathVariable Long cropVarietyId) {
        CropVarietyDto cropVariety = cropService.getCropVarietyById(cropVarietyId);
        return ResponseEntity.ok(cropVariety);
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
