package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.users.UnitDto;
import com.agritradeinsights.backend.entity.Unit;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.exception.UniqueConstraintViolationException; // Assuming this exists
import com.agritradeinsights.backend.mapper.UnitMapper;
import com.agritradeinsights.backend.repository.MarketDataRepository;
import com.agritradeinsights.backend.repository.UnitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class UnitServiceImpl implements UnitService {

    private static final Logger log = LoggerFactory.getLogger(UnitServiceImpl.class);

    @Autowired private UnitRepository unitRepository;
    @Autowired private UnitMapper unitMapper;
    @Autowired private MarketDataRepository marketDataRepository; // To check usage before delete

    @Override
    @Transactional(readOnly = true)
    public List<UnitDto> getAllUnits() {
        log.debug("Fetching all units");
        List<Unit> units = unitRepository.findAll();
        return unitMapper.toDtoList(units);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UnitDto> getUnitById(Long id) {
        log.debug("Fetching unit by ID: {}", id);
        return unitRepository.findById(id).map(unitMapper::toDto);
    }

    @Override
    public UnitDto createUnit(UnitDto unitDto) {
        log.info("Creating new unit: {}", unitDto.getName());
        // Check for uniqueness (case-insensitive name)
        unitRepository.findByNameIgnoreCase(unitDto.getName()).ifPresent(existing -> {
             throw new UniqueConstraintViolationException("Unit", "name", unitDto.getName());
        });

        Unit unit = unitMapper.toEntity(unitDto);
        try {
            Unit savedUnit = unitRepository.save(unit);
            log.info("Unit created successfully with ID: {}", savedUnit.getId());
            return unitMapper.toDto(savedUnit);
        } catch (DataIntegrityViolationException e) {
            log.error("Data integrity violation during unit creation for name {}: {}", unitDto.getName(), e.getMessage());
            throw new UniqueConstraintViolationException("Unit", "name", unitDto.getName());
        }
    }

    @Override
    public UnitDto updateUnit(Long id, UnitDto unitDto) {
        log.info("Updating unit with ID: {}", id);
        Unit existingUnit = unitRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Unit", "id", id));

        // Check if name is being changed and if the new name already exists for another unit
        if (!existingUnit.getName().equalsIgnoreCase(unitDto.getName())) {
            unitRepository.findByNameIgnoreCase(unitDto.getName()).ifPresent(otherUnit -> {
                if (!otherUnit.getId().equals(id)) { // Ensure it's not the same unit
                     throw new UniqueConstraintViolationException("Unit", "name", unitDto.getName());
                }
            });
        }

        unitMapper.updateEntityFromDto(unitDto, existingUnit);
        try {
             Unit updatedUnit = unitRepository.save(existingUnit);
             log.info("Unit updated successfully for ID: {}", updatedUnit.getId());
             return unitMapper.toDto(updatedUnit);
        } catch (DataIntegrityViolationException e) {
             log.error("Data integrity violation during unit update for ID {}: {}", id, e.getMessage());
             throw new UniqueConstraintViolationException("Unit", "name", unitDto.getName());
        }
    }

    @Override
    public void deleteUnit(Long id) {
        log.warn("Deleting unit with ID: {}", id);
        Unit unit = unitRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Unit", "id", id));

        // --- Dependency Check ---
        // Check if any PriceData entries are using this Unit
        // Use existsBy... query for efficiency if added to PriceDataRepository
        boolean isUsed = marketDataRepository.existsByUnitId(id); // Add this method to PriceDataRepository
        if (isUsed) {
             log.error("Attempted to delete Unit ID {} which is still in use by PriceData.", id);
             throw new DataIntegrityViolationException("Cannot delete Unit ID " + id + " as it is currently referenced by PriceData records.");
             // Or handle differently (e.g., soft delete, prevent deletion via UI)
        }

        unitRepository.delete(unit);
        log.info("Unit deleted successfully for ID: {}", id);
    }
}
