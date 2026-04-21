package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.OperationalAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

// JpaSpecificationExecutor for dynamic filtering
@Repository
public interface OperationalAlertRepository extends JpaRepository<OperationalAlert, Long>, JpaSpecificationExecutor<OperationalAlert> {
    // Custom query methods can be added here if Specifications become too complex for common queries
}
