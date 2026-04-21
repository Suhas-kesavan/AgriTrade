// --- service/OperationalAlertService.java (Interface) ---
package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.OperationalAlertCreateDto;
import com.agritradeinsights.backend.dto.OperationalAlertDto;
import com.agritradeinsights.backend.dto.OperationalAlertUpdateDto;
import com.agritradeinsights.backend.entity.OperationalAlert;
import com.agritradeinsights.backend.entity.enums.AlertSeverity; // Import enums
import com.agritradeinsights.backend.entity.enums.AlertStatus;
import com.agritradeinsights.backend.entity.enums.ERole;
import com.agritradeinsights.backend.mapper.OperationalAlertMapper;
import com.agritradeinsights.backend.repository.OperationalAlertRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Service interface for managing OperationalAlert entities.
 */
public interface OperationalAlertService {

    /**
     * Creates a new operational alert.
     * The issuer is set to the currently authenticated user.
     * @param createDto DTO containing data for the new alert.
     * @return The created OperationalAlertDto.
     */
    OperationalAlertDto createOperationalAlert(OperationalAlertCreateDto createDto);

    /**
     * Updates an existing operational alert.
     * Only users with appropriate permissions (e.g., issuer or ADMIN) can update.
     * @param id The ID of the alert to update.
     * @param updateDto DTO containing updated data.
     * @return The updated OperationalAlertDto.
     */
    OperationalAlertDto updateOperationalAlert(Long id, OperationalAlertUpdateDto updateDto);

    /**
     * Deletes an operational alert.
     * Only users with appropriate permissions (e.g., issuer or ADMIN) can delete.
     * @param id The ID of the alert to delete.
     */
    void deleteOperationalAlert(Long id);

    /**
     * Finds an operational alert by its ID.
     * @param id The ID of the alert.
     * @return Optional containing OperationalAlertDto if found.
     */
    Optional<OperationalAlertDto> findOperationalAlertById(Long id);

    /**
     * Finds operational alerts based on filter criteria, paginated.
     * Filters can include status, severity, targetRegion, and targetUserRole.
     * If targetRegion/targetUserRole are not provided by an officer, it might default to their region/role.
     * @param status Optional filter by AlertStatus.
     * @param severity Optional filter by AlertSeverity.
     * @param targetRegion Optional filter by target region.
     * @param targetUserRole Optional filter by target user role.
     * @param pageable Pagination and sorting information.
     * @return A Page of OperationalAlertDto matching the criteria.
     */
    Page<OperationalAlertDto> findFilteredOperationalAlerts(
            Optional<AlertStatus> status,
            Optional<AlertSeverity> severity,
            Optional<String> targetRegion,
            Optional<ERole> targetUserRole,
            Pageable pageable
    );
}
