package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.SettingDto;
import com.agritradeinsights.backend.dto.SettingFilterDto; // Import Filter DTO
import com.agritradeinsights.backend.dto.SettingUpdateDto;
import com.agritradeinsights.backend.service.SettingService;
import com.google.common.base.CaseFormat; // Import Guava CaseFormat
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page; // Import Page
import org.springframework.data.domain.PageRequest; // Import PageRequest
import org.springframework.data.domain.Pageable; // Import Pageable
import org.springframework.data.domain.Sort; // Import Sort
import org.springframework.data.web.PageableDefault; // Import PageableDefault
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * REST Controller for managing application Settings.
 * Requires ADMIN role for all operations. Includes filtering and pagination.
 */
@RestController
@RequestMapping("/api/settings")
@PreAuthorize("hasRole('ADMIN')")
public class SettingController {

    private static final Logger log = LoggerFactory.getLogger(SettingController.class);

    @Autowired
    private SettingService settingService;

    /**
     * Gets a paginated and filtered list of application settings.
     * Supports filtering by key prefix, description content, and editable status.
     * Supports pagination and sorting (maps snake_case sort params).
     * Example: GET /api/settings?page=0&size=10&sort=setting_key,asc&editable=true&key_prefix=app.
     *
     * @param keyPrefix Optional filter for keys starting with this prefix.
     * @param descriptionContains Optional filter for descriptions containing this text.
     * @param editable Optional filter for editable status (true/false).
     * @param pageable Pagination and sorting information.
     * @return A Page of SettingDto matching the criteria.
     */
    @GetMapping
    public ResponseEntity<Page<SettingDto>> getAllSettings(
            // --- Filter Parameters (use snake_case) ---
            @RequestParam(name = "key_prefix", required = false) String keyPrefix,
            @RequestParam(name = "description_contains", required = false) String descriptionContains,
            @RequestParam(name = "editable", required = false) Boolean editable,
            // --- End Filter Parameters ---
            @PageableDefault(size = 20, sort = "settingKey", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        log.info("Admin request received for settings list (Raw Pageable): {}, Filters: [Prefix='{}', Desc='{}', Editable={}]",
                pageable, keyPrefix, descriptionContains, editable);

        // --- Create Filter DTO ---
        SettingFilterDto filter = new SettingFilterDto();
        filter.setKeyPrefix(keyPrefix);
        filter.setDescriptionContains(descriptionContains);
        filter.setEditable(editable);
        // --- End Create Filter DTO ---

        // --- Map Sort Properties ---
        Pageable mappedPageable = mapSortPropertiesToCamelCase(pageable);
        log.info("Mapped Pageable for Service: {}", mappedPageable);
        // --- End Mapping ---

        Page<SettingDto> settingsPage = settingService.getAllSettings(filter, mappedPageable);
        return ResponseEntity.ok(settingsPage);
    }

    /**
     * Gets a specific setting by its key.
     * @param settingKey The key of the setting (passed in snake_case).
     * @return The SettingDto or 404 Not Found.
     */
    @GetMapping("/{setting_key}")
    public ResponseEntity<SettingDto> getSettingByKey(@PathVariable("setting_key") String settingKey) {
        log.info("Admin request received for setting by key: {}", settingKey);
        return settingService.getSettingByKey(settingKey)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Updates the value of a specific setting. Only editable settings can be updated.
     * @param settingKey The key of the setting to update (passed in snake_case).
     * @param updateDto DTO containing the new setting value (JSON expected in snake_case).
     * @return The updated SettingDto.
     */
    @PutMapping("/{setting_key}")
    public ResponseEntity<SettingDto> updateSetting(
            @PathVariable("setting_key") String settingKey,
            @Valid @RequestBody SettingUpdateDto updateDto // Use @Valid if validation added
    ) {
        log.info("Admin request received to update setting with key: {}", settingKey);
        SettingDto updatedSetting = settingService.updateSetting(settingKey, updateDto);
        return ResponseEntity.ok(updatedSetting);
    }

    /**
     * Creates a new application setting.
     * @param createDto DTO containing setting key, value, description, editable status.
     * @return The created SettingDto.
     */
    @PostMapping
    @Validated(SettingDto.CreateValidation.class) // Apply validation group
    public ResponseEntity<SettingDto> createSetting(
            @RequestBody SettingDto createDto // Use full DTO for creation
    ) {
        log.info("Admin request received to create setting with key: {}", createDto.getSettingKey());
        SettingDto createdSetting = settingService.createSetting(createDto);
        return new ResponseEntity<>(createdSetting, HttpStatus.CREATED);
    }

    /**
     * Deletes an application setting by its key.
     * @param settingKey The key of the setting to delete.
     * @return 204 No Content on success.
     */
    @DeleteMapping("/{setting_key}")
    public ResponseEntity<Void> deleteSetting(@PathVariable("setting_key") String settingKey) {
        log.info("Admin request received to delete setting with key: {}", settingKey);
        settingService.deleteSetting(settingKey);
        return ResponseEntity.noContent().build();
    }


    // --- Helper Method for Sort Mapping (Conditional Conversion) ---
    private Pageable mapSortPropertiesToCamelCase(Pageable pageable) {
        Sort originalSort = pageable.getSort();
        if (originalSort.isUnsorted()) {
            return pageable; // No sorting requested
        }

        List<Sort.Order> mappedOrders = originalSort.stream()
                .map(order -> {
                    String property = order.getProperty();
                    String mappedProperty = property; // Default to original

                    if (property.contains("_")) { // Only convert if likely snake_case
                        try {
                            mappedProperty = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, property);
                            log.trace("Mapping sort property '{}' to '{}'", property, mappedProperty);
                        } catch (Exception e) {
                            log.warn("Could not convert sort property '{}' from snake_case to camelCase: {}", property, e.getMessage());
                            mappedProperty = property;
                        }
                    } else {
                        log.trace("Sort property '{}' assumed to be camelCase, no mapping applied.", property);
                    }
                    return order.isAscending() ? Sort.Order.asc(mappedProperty) : Sort.Order.desc(mappedProperty);
                })
                .collect(Collectors.toList());

        Sort mappedSort = Sort.by(mappedOrders);

        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), mappedSort);
    }
}
