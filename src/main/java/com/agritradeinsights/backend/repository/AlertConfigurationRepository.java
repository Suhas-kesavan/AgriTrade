package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.AlertConfiguration;
import com.agritradeinsights.backend.entity.CropVariety;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlertConfigurationRepository extends JpaRepository<AlertConfiguration, Long>, JpaSpecificationExecutor<AlertConfiguration> {
    // Add this method
    void deleteAllByCropVariety(CropVariety cropVariety);

    // --- Existing Methods ---
    Page<AlertConfiguration> findByUserId(Long userId, Pageable pageable);

    Page<AlertConfiguration> findByUserIdAndIsActive(Long userId, boolean isActive, Pageable pageable);

    Optional<AlertConfiguration> findByIdAndUserId(Long id, Long userId);

    List<AlertConfiguration> findAllByIsActiveTrue();

    boolean existsByIdAndUserId(Long id, Long userId);

    // --- NEW Methods for Dashboard ---

    /**
     * Counts active alert configurations for a specific user.
     *
     * @param userId   The ID of the user.
     * @param isActive The active status (typically true).
     * @return The count of matching alert configurations.
     */
    long countByUserIdAndIsActive(Long userId, boolean isActive);

    /**
     * Finds alert configurations for a user where lastTriggeredAt is not null,
     * ordered by lastTriggeredAt descending (most recent first), with pagination.
     *
     * @param userId   The ID of the user.
     * @param pageable Pagination/sorting information (should include sort by lastTriggeredAt desc).
     * @return A Page of recently triggered alert configurations.
     */
    Page<AlertConfiguration> findByUserIdAndLastTriggeredAtNotNull(Long userId, Pageable pageable);

    /**
     * Finds all active alerts for a user (simple list, no pagination).
     * Useful for getting criteria for trend calculations.
     *
     * @param userId   The ID of the user.
     * @param isActive The active status (typically true).
     * @return A List of matching alert configurations.
     */
    List<AlertConfiguration> findByUserIdAndIsActive(Long userId, boolean isActive); // Overload for simple list

    // Inside AlertConfigurationRepository interface
    boolean existsByMarketId(Long marketId);
}
