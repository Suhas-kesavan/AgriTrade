package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.Unit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UnitRepository extends JpaRepository<Unit, Long> {
    Optional<Unit> findByNameIgnoreCase(String name); // Find by name if needed
}
