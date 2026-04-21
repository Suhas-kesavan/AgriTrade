package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.enums.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor; // <-- IMPORT THIS
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
// Extend BOTH JpaRepository AND JpaSpecificationExecutor
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    // Keep existing methods
    Optional<User> findByEmail(String email);
    Boolean existsByEmail(String email);

    long countByCreatedAtAfter(Instant thirtyDaysAgo);

    long countByRegion(String region);

    long countByRegionAndCreatedAtAfter(String region, Instant thirtyDaysAgo);

    // You automatically inherit methods like:
    // Optional<T> findOne(@Nullable Specification<T> spec);
    // List<T> findAll(@Nullable Specification<T> spec);
    // Page<T> findAll(@Nullable Specification<T> spec, Pageable pageable); // <-- The one you need!
    // List<T> findAll(@Nullable Specification<T> spec, Sort sort);
    // long count(@Nullable Specification<T> spec);
    @Query("SELECT r.name, COUNT(u.id) FROM User u JOIN u.roles r GROUP BY r.name")
    List<Object[]> countUsersByRole();


    long countByEnabledFalse();

    @Query(value = "SELECT CAST(DATE_TRUNC(:period, u.created_at) AS VARCHAR) AS time_period, COUNT(u.id) " +
            "FROM users u WHERE u.created_at >= :startDate AND u.created_at < :endDate " +
            "GROUP BY time_period " + // <<< GROUP BY alias
            "ORDER BY time_period", nativeQuery = true) // <<< ORDER BY alias
    List<Object[]> countUsersGroupedByTimePeriod(
            @Param("period") String period,
            @Param("startDate") Instant startDate,
            @Param("endDate") Instant endDate
    );
}
