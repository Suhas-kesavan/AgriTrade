package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.enums.ERole;
import com.agritradeinsights.backend.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Integer> {
    Optional<Role> findByName(ERole name);
}
