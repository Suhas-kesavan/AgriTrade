package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.AlertConfigurationCreateUpdateDto;
import com.agritradeinsights.backend.dto.AlertConfigurationDto;
import com.agritradeinsights.backend.entity.*; // Market, Unit, CropVariety, User, AlertConfiguration
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.mapper.AlertConfigurationMapper;
import com.agritradeinsights.backend.repository.*; // AlertConfig, User, CropVariety, Market repos
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class AlertConfigurationServiceImpl implements AlertConfigurationService {

    private static final Logger log = LoggerFactory.getLogger(AlertConfigurationServiceImpl.class);

    @Autowired private AlertConfigurationRepository alertRepository;
    @Autowired private AlertConfigurationMapper alertMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private CropVarietyRepository cropVarietyRepository;
    @Autowired private MarketRepository marketRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<AlertConfigurationDto> findAllForCurrentUser(Pageable pageable, Boolean activeOnly) {
        Long currentUserId = getCurrentUserId();
        log.debug("Fetching alerts for user ID: {}, activeOnly={}", currentUserId, activeOnly);
        Page<AlertConfiguration> page;
        if (activeOnly != null) {
            page = alertRepository.findByUserIdAndIsActive(currentUserId, activeOnly, pageable);
        } else {
            page = alertRepository.findByUserId(currentUserId, pageable);
        }
        return page.map(alertMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlertConfigurationDto> findByIdForCurrentUser(Long id) {
        Long currentUserId = getCurrentUserId();
        log.debug("Fetching alert ID {} for user ID: {}", id, currentUserId);
        return alertRepository.findByIdAndUserId(id, currentUserId)
                              .map(alertMapper::toDto);
    }

    @Override
    public AlertConfigurationDto createAlert(AlertConfigurationCreateUpdateDto createDto) {
        Long currentUserId = getCurrentUserId();
        log.info("User ID {} creating alert for crop variety ID {}", currentUserId, createDto.getCropVarietyId());

        // Fetch related entities
        User user = userRepository.getReferenceById(currentUserId); // Get user reference
        CropVariety cropVariety = cropVarietyRepository.findById(createDto.getCropVarietyId())
            .orElseThrow(() -> new ResourceNotFoundException("CropVariety", "id", createDto.getCropVarietyId()));
        Market market = null; // Market is optional
        if (createDto.getMarketId() != null) {
            market = marketRepository.findById(createDto.getMarketId())
                .orElseThrow(() -> new ResourceNotFoundException("Market", "id", createDto.getMarketId()));
        }

        // Map DTO to entity
        AlertConfiguration alert = alertMapper.toEntity(createDto);

        // Set relationships and owner
        alert.setUser(user);
        alert.setCropVariety(cropVariety);
        alert.setMarket(market); // Set market (can be null)
        // isActive defaults to true from DTO if not provided, or uses provided value

        AlertConfiguration savedAlert = alertRepository.save(alert);
        log.info("Alert created successfully with ID {} for user ID {}", savedAlert.getId(), currentUserId);
        return alertMapper.toDto(savedAlert);
    }

    @Override
    public AlertConfigurationDto updateAlert(Long id, AlertConfigurationCreateUpdateDto updateDto) {
        Long currentUserId = getCurrentUserId();
        log.info("User ID {} updating alert ID {}", currentUserId, id);

        // Fetch existing alert ensuring it belongs to the current user
        AlertConfiguration existingAlert = alertRepository.findByIdAndUserId(id, currentUserId)
             .orElseThrow(() -> new ResourceNotFoundException("AlertConfiguration", "id (owned by user " + currentUserId + ")", id));

        // Fetch related entities IF IDs are changing
        if (updateDto.getCropVarietyId() != null && !updateDto.getCropVarietyId().equals(existingAlert.getCropVariety().getId())) {
             CropVariety newCropVariety = cropVarietyRepository.findById(updateDto.getCropVarietyId())
                .orElseThrow(() -> new ResourceNotFoundException("CropVariety", "id", updateDto.getCropVarietyId()));
             existingAlert.setCropVariety(newCropVariety);
        }
         if (updateDto.getMarketId() != null) { // If market ID provided in update
              if (existingAlert.getMarket() == null || !updateDto.getMarketId().equals(existingAlert.getMarket().getId())) {
                Market newMarket = marketRepository.findById(updateDto.getMarketId())
                   .orElseThrow(() -> new ResourceNotFoundException("Market", "id", updateDto.getMarketId()));
                existingAlert.setMarket(newMarket);
              }
         } else { // If market ID is null or not provided in update, unset it
             existingAlert.setMarket(null);
         }

        // Update basic fields using mapper (handles nulls via @BeanMapping)
        alertMapper.updateEntityFromDto(updateDto, existingAlert);

        AlertConfiguration updatedAlert = alertRepository.save(existingAlert);
        log.info("Alert ID {} updated successfully for user ID {}", updatedAlert.getId(), currentUserId);
        return alertMapper.toDto(updatedAlert);
    }

    @Override
    public void deleteAlert(Long id) {
         Long currentUserId = getCurrentUserId();
         log.warn("User ID {} deleting alert ID {}", currentUserId, id); // Warn for delete

         // Ensure the alert exists and belongs to the user before deleting
        if (!alertRepository.existsByIdAndUserId(id, currentUserId)) {
            // Throwing exception prevents deleting alerts of other users
            throw new ResourceNotFoundException("AlertConfiguration", "id (owned by user " + currentUserId + ")", id);
        }
        alertRepository.deleteById(id); // Standard hard delete
        log.info("Alert ID {} deleted successfully for user ID {}", id, currentUserId);
    }

    // Helper to get current user ID (ensure this exists and is robust)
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
             throw new IllegalStateException("Unexpected principal type in security context.");
         }
    }
}
