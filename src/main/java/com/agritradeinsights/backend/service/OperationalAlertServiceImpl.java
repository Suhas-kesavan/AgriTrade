// --- service/OperationalAlertServiceImpl.java (Implementation) ---
package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.OperationalAlertCreateDto;
import com.agritradeinsights.backend.dto.OperationalAlertDto;
import com.agritradeinsights.backend.dto.OperationalAlertUpdateDto;
import com.agritradeinsights.backend.entity.OperationalAlert;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.enums.AlertSeverity;
import com.agritradeinsights.backend.entity.enums.AlertStatus;
import com.agritradeinsights.backend.entity.enums.ERole;
import com.agritradeinsights.backend.exception.ForbiddenAccessException; // Create this custom exception
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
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
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class OperationalAlertServiceImpl implements OperationalAlertService {

    private static final Logger log = LoggerFactory.getLogger(OperationalAlertServiceImpl.class);

    @Autowired
    private OperationalAlertRepository alertRepository;
    @Autowired private OperationalAlertMapper alertMapper;
    @Autowired private UserRepository userRepository; // For fetching User reference

    @Override
    public OperationalAlertDto createOperationalAlert(OperationalAlertCreateDto createDto) {
        User currentUser = getCurrentUserEntity();
        log.info("User ID {} ({}) creating operational alert: {}", currentUser.getId(), currentUser.getEmail(), createDto.getTitle());

        OperationalAlert alert = alertMapper.createDtoToEntity(createDto);
        alert.setIssuedBy(currentUser);

        // If status is PUBLISHED on creation and expiresAt is in the past, make it DRAFT or error?
        if (alert.getStatus() == AlertStatus.ACTIVE && alert.getExpiresAt() != null && alert.getExpiresAt().isBefore(Instant.now())) {
            log.warn("Attempt to create ACTIVE alert with past expiry. Setting status to DRAFT. Title: {}", createDto.getTitle());
            alert.setStatus(AlertStatus.DRAFT); // Or throw IllegalArgumentException
        }

        OperationalAlert savedAlert = alertRepository.save(alert);
        log.info("Operational alert created successfully with ID: {}", savedAlert.getId());
        return alertMapper.toDto(savedAlert);
    }

    @Override
    public OperationalAlertDto updateOperationalAlert(Long id, OperationalAlertUpdateDto updateDto) {
        User currentUser = getCurrentUserEntity();
        log.info("User ID {} ({}) updating operational alert ID: {}", currentUser.getId(), currentUser.getEmail(), id);

        OperationalAlert existingAlert = alertRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("OperationalAlert", "id", id));

        // Authorization Check: Only issuer or ADMIN can update
        // REGIONAL_OFFICER might update alerts for their region if issued by admin or other officers in same region.
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(role -> role.getName() == ERole.ROLE_ADMIN);
        boolean isOfficer = currentUser.getRoles().stream().anyMatch(role -> role.getName() == ERole.ROLE_REGIONAL_OFFICER);

        if (!isAdmin && !existingAlert.getIssuedBy().getId().equals(currentUser.getId())) {
            // If officer, check if they can manage alerts in this alert's targetRegion
            if (isOfficer && existingAlert.getTargetRegion() != null && existingAlert.getTargetRegion().equals(currentUser.getRegion())) {
                log.debug("Officer {} is updating alert {} for their region {}", currentUser.getEmail(), id, currentUser.getRegion());
            } else {
                log.error("User ID {} attempted to update operational alert ID {} not owned by them and without admin/officer regional rights.", currentUser.getId(), id);
                throw new ForbiddenAccessException("You do not have permission to update this alert.");
            }
        }

        alertMapper.updateEntityFromDto(updateDto, existingAlert);

        // Handle status transition logic if needed (e.g., auto-set expiry if status becomes RESOLVED)
        if (existingAlert.getStatus() == AlertStatus.ACTIVE && existingAlert.getExpiresAt() != null && existingAlert.getExpiresAt().isBefore(Instant.now())) {
            log.warn("Updating alert ID {} to ACTIVE with past expiry. Consider setting status to EXPIRED or DRAFT.", id);
            // existingAlert.setStatus(AlertStatus.EXPIRED); // Example auto-correction
        }


        OperationalAlert updatedAlert = alertRepository.save(existingAlert);
        log.info("Operational alert ID {} updated successfully.", updatedAlert.getId());
        return alertMapper.toDto(updatedAlert);
    }

    @Override
    public void deleteOperationalAlert(Long id) {
        User currentUser = getCurrentUserEntity();
        log.warn("User ID {} ({}) attempting to delete operational alert ID: {}", currentUser.getId(), currentUser.getEmail(), id);

        OperationalAlert alert = alertRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("OperationalAlert", "id", id));

        // Authorization Check (similar to update)
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(role -> role.getName() == ERole.ROLE_ADMIN);
        boolean isOfficer = currentUser.getRoles().stream().anyMatch(role -> role.getName() == ERole.ROLE_REGIONAL_OFFICER);

        if (!isAdmin && !alert.getIssuedBy().getId().equals(currentUser.getId())) {
             if (isOfficer && alert.getTargetRegion() != null && alert.getTargetRegion().equals(currentUser.getRegion())) {
                log.debug("Officer {} is deleting alert {} for their region {}", currentUser.getEmail(), id, currentUser.getRegion());
            } else {
                log.error("User ID {} attempted to delete operational alert ID {} not owned by them and without admin/officer regional rights.", currentUser.getId(), id);
                throw new ForbiddenAccessException("You do not have permission to delete this alert.");
            }
        }

        alertRepository.delete(alert);
        log.info("Operational alert ID {} deleted successfully.", id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OperationalAlertDto> findOperationalAlertById(Long id) {
        log.debug("Fetching operational alert by ID: {}", id);
        // TODO: Add visibility logic based on user role/region if this is not admin-only
        return alertRepository.findById(id).map(alertMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OperationalAlertDto> findFilteredOperationalAlerts(
            Optional<AlertStatus> status,
            Optional<AlertSeverity> severity,
            Optional<String> targetRegion,
            Optional<ERole> targetUserRole,
            Pageable pageable
    ) {
        User currentUser = getCurrentUserEntity(); // Get current user for context
        log.debug("Fetching filtered operational alerts for user ID {}, pageable: {}", currentUser.getId(), pageable);

        Specification<OperationalAlert> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            status.ifPresent(s -> predicates.add(cb.equal(root.get("status"), s)));
            severity.ifPresent(s -> predicates.add(cb.equal(root.get("severity"), s)));
            targetRegion.ifPresent(r -> {
                if (StringUtils.hasText(r)) {
                    predicates.add(cb.equal(cb.lower(root.get("targetRegion")), r.toLowerCase()));
                } else { // If empty string is passed for region, interpret as "no region" (null)
                    predicates.add(cb.isNull(root.get("targetRegion")));
                }
            });
            targetUserRole.ifPresent(r -> predicates.add(cb.equal(root.get("targetUserRole"), r)));

            // --- Visibility Logic for Non-Admins (e.g., REGIONAL_OFFICER) ---
            boolean isAdmin = currentUser.getRoles().stream().anyMatch(role -> role.getName() == ERole.ROLE_ADMIN);
            if (!isAdmin) {
                // Officers see alerts targeted to their region OR alerts with no specific region
                // AND alerts targeted to their role OR alerts with no specific target role OR alerts targeted to a general user role.
                Predicate regionPredicate = cb.or(
                    cb.isNull(root.get("targetRegion")),
                    cb.equal(cb.lower(root.get("targetRegion")), currentUser.getRegion() != null ? currentUser.getRegion().toLowerCase() : "___NEVER_MATCH_THIS_NULL_REGION___")
                );

                // Match if alert's target role is null, or matches officer's role, or matches general FARMER/TRADER roles
                Predicate rolePredicate = cb.or(
                    cb.isNull(root.get("targetUserRole")),
                    cb.equal(root.get("targetUserRole"), ERole.ROLE_REGIONAL_OFFICER), // Alerts for their role
                    cb.equal(root.get("targetUserRole"), ERole.ROLE_FARMER), // General alerts they might manage
                    cb.equal(root.get("targetUserRole"), ERole.ROLE_TRADER)  // General alerts they might manage
                    // Add other roles an officer might see
                );
                // Only show ACTIVE or ACKNOWLEDGED alerts to non-admins by default unless status filter is applied
                if (status.isEmpty()) {
                    predicates.add(root.get("status").in(AlertStatus.ACTIVE, AlertStatus.ACKNOWLEDGED));
                }


                predicates.add(cb.and(regionPredicate, rolePredicate));
            }
            // Admins see all by default if no filters are applied.

            // Filter out expired alerts unless explicitly requested by status filter
            if (status.isEmpty() || (status.isPresent() && status.get() != AlertStatus.EXPIRED)) {
                 predicates.add(cb.or(
                     cb.isNull(root.get("expiresAt")),
                     cb.greaterThan(root.get("expiresAt"), Instant.now())
                 ));
            }


            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<OperationalAlert> alertPage = alertRepository.findAll(spec, pageable);
        return alertPage.map(alertMapper::toDto);
    }

    // Helper to get current User Entity (ensure this exists and is robust)
    private User getCurrentUserEntity() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("Cannot determine current authenticated user.");
        }
        Object principal = authentication.getPrincipal();
        Long userId;
        if (principal instanceof UserDetailsImpl) {
            userId = ((UserDetailsImpl) principal).getId();
        } else {
            log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
            throw new IllegalStateException("Unexpected principal type in security context.");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User (current)", "id from security context", userId));
    }
}
