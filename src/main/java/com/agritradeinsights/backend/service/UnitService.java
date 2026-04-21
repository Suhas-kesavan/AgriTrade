package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.users.UnitDto;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for managing Unit entities.
 */
public interface UnitService {

    List<UnitDto> getAllUnits(); // No pagination needed usually

    Optional<UnitDto> getUnitById(Long id);

    UnitDto createUnit(UnitDto unitDto);

    UnitDto updateUnit(Long id, UnitDto unitDto);

    void deleteUnit(Long id);
}
