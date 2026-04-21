package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.SettingDto;
import com.agritradeinsights.backend.dto.SettingFilterDto; // Import Filter DTO
import com.agritradeinsights.backend.dto.SettingUpdateDto;
import com.agritradeinsights.backend.entity.Setting;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.exception.UniqueConstraintViolationException;
import com.agritradeinsights.backend.mapper.SettingMapper;
import com.agritradeinsights.backend.repository.SettingRepository;
import jakarta.persistence.criteria.Predicate; // Import criteria package
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page; // Import Page
import org.springframework.data.domain.Pageable; // Import Pageable
import org.springframework.data.jpa.domain.Specification; // Import Specification
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils; // Import StringUtils

import java.util.ArrayList; // Import ArrayList
import java.util.List;
import java.util.Optional;

@Service
@Transactional
@CacheConfig(cacheNames = {SettingServiceImpl.SETTINGS_CACHE_NAME})
public class SettingServiceImpl implements SettingService {

    private static final Logger log = LoggerFactory.getLogger(SettingServiceImpl.class);
    public static final String SETTINGS_CACHE_NAME = "settings";

    @Autowired private SettingRepository settingRepository;
    @Autowired private SettingMapper settingMapper;

    @Override
    @Transactional(readOnly = true)
    // NOTE: Caching a filtered/paginated result is complex. The default key won't work well.
    // Consider removing @Cacheable here or implementing a custom KeyGenerator if caching
    // specific filter/page combinations is truly needed. For simplicity, let's remove it for now.
    // @Cacheable
    public Page<SettingDto> getAllSettings(SettingFilterDto filter, Pageable pageable) {
        log.debug("Fetching filtered settings: filters={}, pageable={}", filter, pageable);

        // Use Specification for dynamic filtering
        Specification<Setting> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(filter.getKeyPrefix())) {
                // Use settingKey which is the ID field name in the entity
                predicates.add(cb.like(cb.lower(root.get("settingKey")), filter.getKeyPrefix().toLowerCase() + "%"));
            }
            if (StringUtils.hasText(filter.getDescriptionContains())) {
                predicates.add(cb.like(cb.lower(root.get("description")), "%" + filter.getDescriptionContains().toLowerCase() + "%"));
            }
            if (filter.getEditable() != null) {
                predicates.add(cb.equal(root.get("editable"), filter.getEditable()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Setting> settingPage = settingRepository.findAll(spec, pageable);
        // Map the Page content to DTOs
        return settingPage.map(settingMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(key = "#key")
    public Optional<SettingDto> getSettingByKey(String key) {
        log.info("DB HIT: Fetching setting by key: {}", key);
        return settingRepository.findById(key).map(settingMapper::toDto);
    }

    @Override
    @CachePut(key = "#key")
    @CacheEvict(cacheNames = SETTINGS_CACHE_NAME, allEntries = true) // Evict list cache (simple strategy)
    public SettingDto updateSetting(String key, SettingUpdateDto updateDto) {
        log.info("Updating setting with key: {} - Cache will be updated/evicted.", key);
        Setting setting = settingRepository.findById(key)
                .orElseThrow(() -> new ResourceNotFoundException("Setting", "key", key));

        if (!setting.isEditable()) {
            log.warn("Attempted to update non-editable setting with key: {}", key);
            throw new IllegalArgumentException("Setting with key '" + key + "' is not editable.");
        }

        settingMapper.updateSettingFromDto(updateDto, setting);
        Setting updatedSetting = settingRepository.save(setting);
        log.info("Setting updated successfully for key: {}", key);
        return settingMapper.toDto(updatedSetting);
    }

    @Override
    @CacheEvict(cacheNames = SETTINGS_CACHE_NAME, allEntries = true) // Evict list cache on create
    public SettingDto createSetting(SettingDto settingDto) {
        log.info("Creating setting with key: {}", settingDto.getSettingKey());
        if (settingRepository.existsById(settingDto.getSettingKey())) {
            throw new UniqueConstraintViolationException("Setting", "key", settingDto.getSettingKey());
        }
        Setting setting = settingMapper.createDtoToEntity(settingDto);
        try {
            Setting savedSetting = settingRepository.save(setting);
            log.info("Setting created successfully for key: {}", savedSetting.getSettingKey());
            return settingMapper.toDto(savedSetting);
        } catch (DataIntegrityViolationException e) {
            log.error("Data integrity violation during setting creation for key {}: {}", settingDto.getSettingKey(), e.getMessage());
            throw new UniqueConstraintViolationException("Setting", "key", settingDto.getSettingKey());
        }
    }

    @Override
    @Caching(evict = {
            @CacheEvict(cacheNames = SETTINGS_CACHE_NAME, key = "#key"), // Evict specific item
            @CacheEvict(cacheNames = SETTINGS_CACHE_NAME, allEntries = true) // Evict list cache
    })
    public void deleteSetting(String key) {
        log.warn("Deleting setting with key: {} - Caches will be evicted.", key);
        Setting setting = settingRepository.findById(key)
                .orElseThrow(() -> new ResourceNotFoundException("Setting", "key", key));

        // Optional: Add isDeletable check if needed
        // if (!setting.isEditable()) { // Reuse editable flag or add isDeletable
        //    throw new IllegalArgumentException("Setting with key '" + key + "' cannot be deleted.");
        // }

        settingRepository.delete(setting);
        log.info("Setting deleted successfully for key: {}", key);
    }
}
