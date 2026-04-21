package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.market.MarketDataCreateDto;
import com.agritradeinsights.backend.dto.market.MarketDataDto;
import com.agritradeinsights.backend.dto.market.MarketDataFilterDto;
import com.agritradeinsights.backend.dto.market.MarketDataUpdateDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for managing MarketData entries.
 * Handles business logic related to market data, including CRUD operations,
 * filtering, and fetching specific views like latest prices or local data.
 */
public interface MarketDataService {

    /**
     * Finds MarketData entries based on filter criteria, with pagination and sorting.
     * The filter can include criteria for standard fields as well as new fields like
     * cropYear, season, source, areaUnitId, etc.
     *
     * @param filter Filter criteria DTO, now potentially including new fields.
     * @param pageable Pagination and sorting information.
     * @return A Page of matching MarketDataDto entries, where MarketDataDto includes new fields.
     */
    Page<MarketDataDto> findFiltered(MarketDataFilterDto filter, Pageable pageable);

    /**
     * Finds a single MarketData entry by its ID.
     *
     * @param id The ID of the entry.
     * @return Optional containing MarketDataDto (which includes new fields) if found.
     */
    Optional<MarketDataDto> findById(Long id);

    /**
     * Creates a new MarketData entry.
     * The createDto may now contain new fields like cropYear, season, area, areaUnitId, actualYield.
     * The service implementation is responsible for validating and mapping these to the entity.
     *
     * @param createDto DTO containing data for the new entry.
     * @return The created MarketDataDto (which includes new fields).
     */
    MarketDataDto create(MarketDataCreateDto createDto);

    /**
     * Updates an existing MarketData entry. Allows partial updates based on DTO fields.
     * The updateDto may now contain new fields for updating.
     *
     * @param id The ID of the entry to update.
     * @param updateDto DTO containing updated data.
     * @return The updated MarketDataDto (which includes new fields).
     */
    MarketDataDto update(Long id, MarketDataUpdateDto updateDto);

    /**
     * Deletes a MarketData entry by its ID.
     *
     * @param id The ID of the entry to delete.
     */
    void delete(Long id);

    /**
     * Retrieves a list of the latest market prices.
     * The specific logic for "latest" is defined in the implementation.
     *
     * @return A list of MarketDataDto (which includes new fields) representing latest prices.
     */
    List<MarketDataDto> getLatestPrices();

    /**
     * Finds local market price data relevant to a specific user, potentially based on their region.
     * The filter can include criteria for standard fields as well as new fields like
     * cropYear, season, etc., if applicable to local price data views.
     *
     * @param userId The ID of the authenticated user.
     * @param filter Filter criteria DTO.
     * @param pageable Pagination and sorting information.
     * @return A Page of matching MarketDataDto entries for local prices.
     */
    Page<MarketDataDto> findLocalPriceData(Long userId, MarketDataFilterDto filter, Pageable pageable);

}
