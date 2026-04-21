package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.MarketInfo;
import com.agritradeinsights.backend.dto.market.MarketDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for managing Market entities.
 */
public interface MarketService {

    Page<MarketDto> getAllMarkets(Pageable pageable);

    Optional<MarketDto> getMarketById(Long id);

    MarketDto createMarket(MarketDto marketDto);

    MarketDto updateMarket(Long id, MarketDto marketDto);

    void deleteMarket(Long id);

    List<MarketDto> getAllMarketsList(); // <<< NEW METHOD SIGNATURE

    List<MarketInfo> getLocalMarketsForUser(Long userId); // <<< NEW METHOD

    Page<MarketInfo> getLocalMarketsForUser(Long userId, Pageable pageable); // <<< UPDATED SIGNATURE

}
