package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.market.MarketDataCreateDto;
import com.agritradeinsights.backend.dto.market.MarketDataDto;
import com.agritradeinsights.backend.dto.market.MarketDataFilterDto;
import com.agritradeinsights.backend.dto.market.MarketDataUpdateDto;
import com.agritradeinsights.backend.entity.*;
import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.mapper.MarketDataMapper;
import com.agritradeinsights.backend.repository.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class MarketDataServiceImpl implements MarketDataService {

    private static final Logger log = LoggerFactory.getLogger(MarketDataServiceImpl.class);

    @Autowired
    private MarketDataRepository marketDataRepository;
    @Autowired
    private MarketDataMapper marketDataMapper;
    @Autowired
    private CropVarietyRepository cropVarietyRepository;
    @Autowired
    private MarketRepository marketRepository;
    @Autowired
    private UnitRepository unitRepository;
    @Autowired
    private UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<MarketDataDto> findFiltered(MarketDataFilterDto filter, Pageable pageable) {
        log.debug("Fetching filtered market data: filters={}, pageable={}", filter, pageable);
        // Use Specification for dynamic filtering
        Specification<MarketData> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filter.getCropVarietyId() != null) {
                predicates.add(cb.equal(root.get("cropVariety").get("id"), filter.getCropVarietyId()));
            }
            if (filter.getMarketId() != null) {
                predicates.add(cb.equal(root.get("market").get("id"), filter.getMarketId()));
            }
            if (filter.getUnitId() != null) {
                predicates.add(cb.equal(root.get("unit").get("id"), filter.getUnitId()));
            }
            if (filter.getDataType() != null) {
                predicates.add(cb.equal(root.get("dataType"), filter.getDataType()));
            }
            if (filter.getStartDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), filter.getStartDate()));
            }
            if (filter.getEndDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), filter.getEndDate()));
            }
            if (StringUtils.hasText(filter.getSource())) {
                predicates.add(cb.like(cb.lower(root.get("source")), "%" + filter.getSource().toLowerCase() + "%"));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<MarketData> marketDataPage = marketDataRepository.findAll(spec, pageable);
        return marketDataPage.map(marketDataMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MarketDataDto> findById(Long id) {
        log.debug("Fetching market data by ID: {}", id);
        return marketDataRepository.findById(id).map(marketDataMapper::toDto);
    }

    @Override
    public MarketDataDto create(MarketDataCreateDto createDto) {
        log.info("Creating new market data entry: cropVarietyId={}, marketId={}, date={}", createDto.getCropVarietyId(), createDto.getMarketId(), createDto.getDate());

        // Fetch related entities
        CropVariety cropVariety = cropVarietyRepository.findById(createDto.getCropVarietyId()).orElseThrow(() -> new ResourceNotFoundException("CropVariety", "id", createDto.getCropVarietyId()));
        Market market = marketRepository.findById(createDto.getMarketId()).orElseThrow(() -> new ResourceNotFoundException("Market", "id", createDto.getMarketId()));
        // Fetch unit only if ID is provided
        Unit unit = null;
        if (createDto.getUnitId() != null) {
            unit = unitRepository.findById(createDto.getUnitId()).orElseThrow(() -> new ResourceNotFoundException("Unit", "id", createDto.getUnitId()));
        }

        // Map DTO to entity (ignoring relationships)
        MarketData marketData = marketDataMapper.createDtoToEntity(createDto);

        // Set fetched relationships
        marketData.setCropVariety(cropVariety);
        marketData.setMarket(market);
        marketData.setUnit(unit); // Set unit (can be null)

        MarketData savedMarketData = marketDataRepository.save(marketData);
        log.info("Market data entry created successfully with ID: {}", savedMarketData.getId());
        return marketDataMapper.toDto(savedMarketData);
    }

    @Override
    public MarketDataDto update(Long id, MarketDataUpdateDto updateDto) {
        log.info("Updating market data entry with ID: {}", id);
        MarketData existingMarketData = marketDataRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MarketData", "id", id));

        // Fetch related entities ONLY if their IDs are provided in the update DTO
        // and are different from the existing ones.
        if (updateDto.getCropVarietyId() != null && !updateDto.getCropVarietyId().equals(existingMarketData.getCropVariety().getId())) {
            CropVariety newCropVariety = cropVarietyRepository.findById(updateDto.getCropVarietyId()).orElseThrow(() -> new ResourceNotFoundException("CropVariety", "id", updateDto.getCropVarietyId()));
            existingMarketData.setCropVariety(newCropVariety);
        }
        if (updateDto.getMarketId() != null && !updateDto.getMarketId().equals(existingMarketData.getMarket().getId())) {
            Market newMarket = marketRepository.findById(updateDto.getMarketId()).orElseThrow(() -> new ResourceNotFoundException("Market", "id", updateDto.getMarketId()));
            existingMarketData.setMarket(newMarket);
        }
        if (updateDto.getUnitId() != null) { // If unit ID is provided in update
            if (existingMarketData.getUnit() == null || !updateDto.getUnitId().equals(existingMarketData.getUnit().getId())) {
                Unit newUnit = unitRepository.findById(updateDto.getUnitId()).orElseThrow(() -> new ResourceNotFoundException("Unit", "id", updateDto.getUnitId()));
                existingMarketData.setUnit(newUnit);
            }
        } else { // If unit ID is explicitly null or not provided in update, maybe allow unsetting it?
            // existingMarketData.setUnit(null); // Uncomment if unsetting unit is desired
        }

        // Use mapper to update basic fields (ignoring nulls from DTO)
        marketDataMapper.updateEntityFromDto(updateDto, existingMarketData);

        MarketData updatedMarketData = marketDataRepository.save(existingMarketData);
        log.info("Market data entry updated successfully for ID: {}", updatedMarketData.getId());
        return marketDataMapper.toDto(updatedMarketData);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MarketDataDto> findLocalPriceData(Long userId, MarketDataFilterDto filter, Pageable pageable) {
        log.debug("Fetching local price data for user ID: {}, filters={}, pageable={}", userId, filter, pageable);

        // 1. Get current user's region
        User currentUser = userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        String userRegion = currentUser.getRegion();

        if (!StringUtils.hasText(userRegion)) {
            log.warn("User ID {} has no region assigned. Returning empty local price data.", userId);
            return Page.empty(pageable);
        }

        // 2. Build Specification with user's region as a mandatory filter
        Specification<MarketData> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // --- Mandatory filters for this endpoint ---
            predicates.add(cb.equal(root.get("dataType"), MarketDataType.PRICE)); // Only PRICE data
            predicates.add(cb.isNotNull(root.get("price"))); // Ensure price is not null

            // Join with Market entity to filter by region
            Join<MarketData, Market> marketJoin = root.join("market");
            predicates.add(cb.equal(cb.lower(marketJoin.get("region")), userRegion.toLowerCase()));

            // --- Optional filters from DTO ---
            if (filter.getCropVarietyId() != null) {
                predicates.add(cb.equal(root.get("cropVariety").get("id"), filter.getCropVarietyId()));
            }
            if (filter.getMarketId() != null) {
                // User might filter by a specific market within their region
                predicates.add(cb.equal(marketJoin.get("id"), filter.getMarketId()));
            }
            // Unit ID filter might not be relevant if we only show PRICE data with its inherent unit
            // if (filter.getUnitId() != null) {
            //     predicates.add(cb.equal(root.get("unit").get("id"), filter.getUnitId()));
            // }
            if (filter.getStartDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("date"), filter.getStartDate()));
            }
            if (filter.getEndDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("date"), filter.getEndDate()));
            }
            if (StringUtils.hasText(filter.getSource())) {
                predicates.add(cb.like(cb.lower(root.get("source")), "%" + filter.getSource().toLowerCase() + "%"));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<MarketData> marketDataPage = marketDataRepository.findAll(spec, pageable);
        return marketDataPage.map(marketDataMapper::toDto);
    }

    @Override
    public void delete(Long id) {
        log.warn("Deleting market data entry with ID: {}", id);
        MarketData marketData = marketDataRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MarketData", "id", id));
        marketDataRepository.delete(marketData);
        log.info("Market data entry deleted successfully for ID: {}", id);


    }

    @Override
    @Transactional(readOnly = true)
    public List<MarketDataDto> getLatestPrices() {
        log.debug("Fetching latest price data for each variety/market combo");
        List<MarketData> latestData = marketDataRepository.findLatestPriceDataForEachVarietyAndMarket(MarketDataType.PRICE);
        // Map the results to DTOs
        return marketDataMapper.toDtoList(latestData);
    }
}
