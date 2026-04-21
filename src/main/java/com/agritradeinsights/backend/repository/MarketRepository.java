package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.Market;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MarketRepository extends JpaRepository<Market, Long> {
    Optional<Market> findByName(String name); // Find by name if needed

    List<Market> findByRegion(String region);

    List<Market> findByRegion(String region, Sort sort);

    Page<Market> findByRegion(String region, Pageable pageable); // <<< UPDATED SIGNATURE


    Optional<Market> findByNameAndRegionAndLocation(String marketName, String state, String district);
}
