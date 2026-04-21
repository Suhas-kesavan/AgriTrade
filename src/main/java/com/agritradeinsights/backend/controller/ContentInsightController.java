package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.ContentFilterDto;
import com.agritradeinsights.backend.dto.content.ContentInsightCreateUpdateDto;
import com.agritradeinsights.backend.dto.content.ContentInsightDto;
import com.agritradeinsights.backend.entity.enums.ContentType;
import com.agritradeinsights.backend.service.ContentInsightService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort; // Import Sort
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import com.google.common.base.CaseFormat; // Using Guava for case conversion

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for managing ContentInsight entities.
 * Handles public read operations and admin CRUD operations.
 * API paths do not include versioning prefix as per user request.
 * Expects/returns snake_case JSON via global Jackson config.
 */
@RestController
@RequestMapping("/api/content")
public class ContentInsightController {

    private static final Logger log = LoggerFactory.getLogger(ContentInsightController.class);

    @Autowired
    private ContentInsightService contentInsightService;

    // --- Public Read Endpoints ---

    /**
     * Gets a paginated list of PUBLISHED content.
     * Supports pagination and sorting (e.g., ?page=0&size=10&sort=published_date,desc)
     * Note: Sorting parameter uses DTO field name (which Jackson converts from snake_case).
     */
    @GetMapping("/public")
    public ResponseEntity<Page<ContentInsightDto>> getPublicContent(
            // --- Filter Request Parameters (use snake_case) ---
            @RequestParam(name = "type", required = false) ContentType type,
            @RequestParam(name = "region", required = false) String region,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "start_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate, // <<< ADDED
            @RequestParam(name = "end_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,       // <<< ADDED
            // --- End Filter Parameters ---
            @PageableDefault(size = 10, sort = "publishedDate", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("Request for public content list (Raw Pageable): {}, Filters: [Type={}, Region={}, Category={}, StartDate={}, EndDate={}]",
                pageable, type, region, category, startDate, endDate); // Updated log

        // --- Create Filter DTO ---
        ContentFilterDto filter = new ContentFilterDto();
        filter.setType(type);
        filter.setRegion(region);
        filter.setCategory(category);
        filter.setStartDate(startDate); // <<< SET
        filter.setEndDate(endDate);     // <<< SET
        // Status is implicitly PUBLISHED in the service method for this endpoint
        // --- End Create Filter DTO ---

        // --- Map Sort Properties ---
        Pageable mappedPageable = mapSortPropertiesToCamelCase(pageable);
        log.info("Mapped Pageable for Service: {}", mappedPageable);
        // --- End Mapping ---

        Page<ContentInsightDto> page = contentInsightService.findAllPublic(filter, mappedPageable);
        return ResponseEntity.ok(page);
    }

    /**
     * Gets a single published content item by its slug.
     * @param slug The URL-friendly slug (snake_case assumed from path).
     * @return The ContentInsightDto or 404 Not Found.
     */
    @GetMapping("/slug/{slug}") // Path variable is implicitly snake_case if needed
    public ResponseEntity<ContentInsightDto> getPublicContentBySlug(@PathVariable("slug") String slug) {
        log.info("Request received for public content by slug: {}", slug);
        // Service layer expects Java variable name (slug)
        return contentInsightService.findBySlugPublic(slug)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // --- Admin Endpoints ---

    /**
     * Gets a paginated list of ALL content (including drafts) for Admin users.
     * Supports pagination and sorting (e.g., ?page=0&size=20&sort=updated_at,desc)
     */
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<ContentInsightDto>> getAllContentAdmin(
            @PageableDefault(size = 20, sort = "updatedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("Request received for admin content list: page={}, size={}, sort={}",
                pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
        Pageable mappedPageable = mapSortPropertiesToCamelCase(pageable); // Map sort params
        log.info("Mapped Pageable for Service: {}", mappedPageable);

        Page<ContentInsightDto> page = contentInsightService.findAllAdmin(mappedPageable);
        return ResponseEntity.ok(page);
    }

    /**
     * Creates new content. Requires ADMIN role.
     * @param createDto DTO containing content details (JSON expected in snake_case).
     * @return The created ContentInsightDto (JSON returned in snake_case).
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ContentInsightDto> createContent(
            @Valid @RequestBody ContentInsightCreateUpdateDto createDto
    ) {
        log.info("Request received to create content with title: {}", createDto.getTitle());
        // DTO has camelCase fields, Jackson maps from snake_case JSON request
        ContentInsightDto createdContent = contentInsightService.createContent(createDto);
        // DTO has camelCase fields, Jackson maps to snake_case JSON response
        return new ResponseEntity<>(createdContent, HttpStatus.CREATED);
    }

    /**
     * Gets any content item by its ID. Requires ADMIN role.
     * @param id The ID of the content.
     * @return The ContentInsightDto or 404 Not Found.
     */
    @GetMapping("/{id}") // Keep path variable simple 'id'
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ContentInsightDto> getContentById(@PathVariable Long id) {
        log.info("Request received for content by ID (Admin): {}", id);
        return contentInsightService.findByIdAdmin(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Updates existing content by ID. Requires ADMIN role.
     * @param id The ID of the content to update.
     * @param updateDto DTO containing updated content details (JSON expected in snake_case).
     * @return The updated ContentInsightDto (JSON returned in snake_case).
     */
    @PutMapping("/{id}") // Keep path variable simple 'id'
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ContentInsightDto> updateContent(
            @PathVariable Long id,
            @Valid @RequestBody ContentInsightCreateUpdateDto updateDto
    ) {
        log.info("Request received to update content with ID: {}", id);
        ContentInsightDto updatedContent = contentInsightService.updateContent(id, updateDto);
        return ResponseEntity.ok(updatedContent);
    }

    /**
     * Deletes content by ID. Requires ADMIN role.
     * @param id The ID of the content to delete.
     * @return 204 No Content on success.
     */
    @DeleteMapping("/{id}") // Keep path variable simple 'id'
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteContent(@PathVariable Long id) {
        log.info("Request received to delete content with ID: {}", id);
        contentInsightService.deleteContent(id);
        return ResponseEntity.noContent().build();
    }

    private Pageable mapSortPropertiesToCamelCase(Pageable pageable) {
        Sort originalSort = pageable.getSort();
        if (originalSort.isUnsorted()) {
            return pageable; // No sorting requested
        }

        List<Sort.Order> mappedOrders = originalSort.stream()
                .map(order -> {
                    String property = order.getProperty();
                    String mappedProperty = property; // Default to original property

                    // --- CONDITIONAL CONVERSION ---
                    // Only convert if the property contains an underscore (likely snake_case)
                    if (property.contains("_")) {
                        try {
                            // Convert snake_case to camelCase
                            mappedProperty = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, property);
                            log.trace("Mapping sort property '{}' to '{}'", property, mappedProperty);
                        } catch (Exception e) {
                            // Log error if conversion fails but keep original property
                            log.warn("Could not convert sort property '{}' from snake_case to camelCase: {}", property, e.getMessage());
                            mappedProperty = property;
                        }
                    } else {
                        // Assume property is already camelCase (e.g., from @PageableDefault)
                        log.trace("Sort property '{}' assumed to be camelCase, no mapping applied.", property);
                    }
                    // --- END CONDITIONAL CONVERSION ---

                    return order.isAscending() ? Sort.Order.asc(mappedProperty) : Sort.Order.desc(mappedProperty);
                })
                .collect(Collectors.toList());

        Sort mappedSort = Sort.by(mappedOrders);

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), mappedSort);
    }

}
