package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.Setting;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// Use String as the ID type since settingKey is the @Id
@Repository
public interface SettingRepository extends JpaRepository<Setting, String> {
    Page<Setting> findAll(Specification<Setting> spec, Pageable pageable);
    // Basic CRUD methods are inherited.
    // Custom finders can be added if needed, e.g., findBy...
}
