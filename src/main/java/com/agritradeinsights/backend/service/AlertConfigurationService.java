package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.AlertConfigurationCreateUpdateDto;
import com.agritradeinsights.backend.dto.AlertConfigurationDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Service interface for managing user-specific AlertConfigurations.
 */
public interface AlertConfigurationService {

    /**
     * Finds all alert configurations for the currently authenticated user.
     * Can optionally filter by active status.
     * @param pageable Pagination information.
     * @param activeOnly If true, only returns active alerts; otherwise returns all.
     * @return A Page of the user's AlertConfigurationDto.
     */
    Page<AlertConfigurationDto> findAllForCurrentUser(Pageable pageable, Boolean activeOnly);

    /**
     * Finds a specific alert configuration by ID, ensuring it belongs to the current user.
     * @param id The ID of the alert configuration.
     * @return Optional containing AlertConfigurationDto if found and owned by user.
     */
    Optional<AlertConfigurationDto> findByIdForCurrentUser(Long id);

    /**
     * Creates a new alert configuration for the currently authenticated user.
     * @param createDto DTO containing data for the new alert.
     * @return The created AlertConfigurationDto.
     */
    AlertConfigurationDto createAlert(AlertConfigurationCreateUpdateDto createDto);

    /**
     * Updates an existing alert configuration owned by the current user.
     * @param id The ID of the alert configuration to update.
     * @param updateDto DTO containing updated data.
     * @return The updated AlertConfigurationDto.
     */
    AlertConfigurationDto updateAlert(Long id, AlertConfigurationCreateUpdateDto updateDto);

    /**
     * Deletes an alert configuration owned by the current user.
     * @param id The ID of the alert configuration to delete.
     */
    void deleteAlert(Long id);
}
