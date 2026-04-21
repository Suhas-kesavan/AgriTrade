package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.users.UnitDto;
import com.agritradeinsights.backend.service.UnitService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for managing Unit entities. Requires ADMIN role.
 */
@RestController
@RequestMapping("/api/units") // Base path for units
@PreAuthorize("hasRole('ADMIN')") // Secure all endpoints for Admin only
public class UnitController {

    private static final Logger log = LoggerFactory.getLogger(UnitController.class);

    @Autowired
    private UnitService unitService;

    /**
     * Gets a list of all units.
     */
    @GetMapping
    public ResponseEntity<List<UnitDto>> getAllUnits() {
        log.info("Admin request received for unit list");
        List<UnitDto> units = unitService.getAllUnits();
        return ResponseEntity.ok(units);
    }

    /**
     * Gets a single unit by its ID.
     * @param id The ID of the unit.
     * @return The UnitDto or 404 Not Found.
     */
    @GetMapping("/{id}")
    public ResponseEntity<UnitDto> getUnitById(@PathVariable Long id) {
        log.info("Admin request received for unit ID: {}", id);
        return unitService.getUnitById(id)
                          .map(ResponseEntity::ok)
                          .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Creates a new unit.
     * @param unitDto DTO containing unit details (JSON expected in snake_case).
     * @return The created UnitDto (JSON returned in snake_case).
     */
    @PostMapping
    public ResponseEntity<UnitDto> createUnit(@Valid @RequestBody UnitDto unitDto) {
        log.info("Admin request received to create unit: {}", unitDto.getName());
        UnitDto createdUnit = unitService.createUnit(unitDto);
        return new ResponseEntity<>(createdUnit, HttpStatus.CREATED);
    }

    /**
     * Updates an existing unit by ID.
     * @param id The ID of the unit to update.
     * @param unitDto DTO containing updated unit details (JSON expected in snake_case).
     * @return The updated UnitDto (JSON returned in snake_case).
     */
    @PutMapping("/{id}")
    public ResponseEntity<UnitDto> updateUnit(
        @PathVariable Long id,
        @Valid @RequestBody UnitDto unitDto
    ) {
        log.info("Admin request received to update unit ID: {}", id);
        UnitDto updatedUnit = unitService.updateUnit(id, unitDto);
        return ResponseEntity.ok(updatedUnit);
    }

    /**
     * Deletes a unit by ID.
     * @param id The ID of the unit to delete.
     * @return 204 No Content on success.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUnit(@PathVariable Long id) {
        log.info("Admin request received to delete unit ID: {}", id);
        unitService.deleteUnit(id);
        return ResponseEntity.noContent().build();
    }
}
