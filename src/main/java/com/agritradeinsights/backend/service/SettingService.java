package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.SettingDto;
import com.agritradeinsights.backend.dto.SettingFilterDto; // Import Filter DTO
import com.agritradeinsights.backend.dto.SettingUpdateDto;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.exception.UniqueConstraintViolationException;
import org.springframework.data.domain.Page; // Import Page
import org.springframework.data.domain.Pageable; // Import Pageable

import java.util.List; // Keep List import if needed elsewhere
import java.util.Optional;

/**
 * Service interface for managing application Settings.
 */
public interface SettingService {

    /**
     * Retrieves a paginated and filtered list of settings.
     * @param filter DTO containing filter criteria.
     * @param pageable Pagination and sorting information.
     * @return A Page of SettingDto matching the criteria.
     */
    Page<SettingDto> getAllSettings(SettingFilterDto filter, Pageable pageable); // Updated signature

    /**
     * Retrieves a specific setting by its key.
     * @param key The unique key of the setting.
     * @return Optional containing SettingDto if found.
     */
    Optional<SettingDto> getSettingByKey(String key);

    /**
     * Updates the value of an existing setting.
     * @param key The unique key of the setting to update.
     * @param updateDto DTO containing the new value.
     * @return The updated SettingDto.
     * @throws ResourceNotFoundException if the setting key does not exist.
     */
    SettingDto updateSetting(String key, SettingUpdateDto updateDto);

    /**
     * Creates a new setting.
     * @param settingDto DTO containing the new setting details (key, value, description, editable).
     * @return The created SettingDto.
     * @throws UniqueConstraintViolationException if the setting key already exists.
     */
    SettingDto createSetting(SettingDto settingDto);

    /**
     * Deletes a setting by its key.
     * @param key The unique key of the setting to delete.
     * @throws ResourceNotFoundException if the setting key does not exist.
     */
    void deleteSetting(String key);
}
