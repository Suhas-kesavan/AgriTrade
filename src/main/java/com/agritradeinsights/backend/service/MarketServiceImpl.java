package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.MarketInfo;
import com.agritradeinsights.backend.dto.market.MarketDto;
import com.agritradeinsights.backend.entity.Market;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.exception.UniqueConstraintViolationException;
import com.agritradeinsights.backend.mapper.CropVarietyMapper;
import com.agritradeinsights.backend.mapper.MarketMapper;
import com.agritradeinsights.backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class MarketServiceImpl implements MarketService {

    private static final Logger log = LoggerFactory.getLogger(MarketServiceImpl.class);

    @Autowired
    private MarketRepository marketRepository;
    @Autowired
    private MarketMapper marketMapper;
    @Autowired
    private MarketDataRepository marketDataRepository; // Inject if not already
    @Autowired
    private AlertConfigurationRepository alertConfigRepository; // Inject if not already

    @Autowired
    private CropRepository cropRepository;
    @Autowired
    private CropVarietyRepository cropVarietyRepository;
    @Autowired
    private UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<MarketDto> getAllMarkets(Pageable pageable) {
        log.debug("Fetching all markets, pageable: {}", pageable);
        Page<Market> marketPage = marketRepository.findAll(pageable);
        return marketPage.map(marketMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MarketDto> getMarketById(Long id) {
        log.debug("Fetching market by ID: {}", id);
        return marketRepository.findById(id).map(marketMapper::toDto);
    }

    @Override
    public MarketDto createMarket(MarketDto marketDto) {
        log.info("Creating new market: {}", marketDto.getName());
        // Check for uniqueness constraint (e.g., by name) before mapping/saving
        marketRepository.findByName(marketDto.getName()).ifPresent(existing -> {
            throw new UniqueConstraintViolationException("Market", "name", marketDto.getName());
        });

        Market market = marketMapper.toEntity(marketDto);
        try {
            Market savedMarket = marketRepository.save(market);
            log.info("Market created successfully with ID: {}", savedMarket.getId());
            return marketMapper.toDto(savedMarket);
        } catch (DataIntegrityViolationException e) {
            // Catch potential DB level unique constraint violation if check above missed race condition
            log.error("Data integrity violation during market creation for name {}: {}", marketDto.getName(), e.getMessage());
            throw new UniqueConstraintViolationException("Market", "name", marketDto.getName());
        }
    }

    @Override
    public MarketDto updateMarket(Long id, MarketDto marketDto) {
        log.info("Updating market with ID: {}", id);
        Market existingMarket = marketRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Market", "id", id));

        // Check if name is being changed and if the new name already exists for another market
        if (!existingMarket.getName().equals(marketDto.getName())) {
            marketRepository.findByName(marketDto.getName()).ifPresent(otherMarket -> {
                if (!otherMarket.getId().equals(id)) { // Ensure it's not the same market
                    throw new UniqueConstraintViolationException("Market", "name", marketDto.getName());
                }
            });
        }

        // Use mapper to update fields
        marketMapper.updateEntityFromDto(marketDto, existingMarket);
        try {
            Market updatedMarket = marketRepository.save(existingMarket);
            log.info("Market updated successfully for ID: {}", updatedMarket.getId());
            return marketMapper.toDto(updatedMarket);
        } catch (DataIntegrityViolationException e) {
            log.error("Data integrity violation during market update for ID {}: {}", id, e.getMessage());
            // This might happen if name constraint check missed a race condition
            throw new UniqueConstraintViolationException("Market", "name", marketDto.getName());
        }
    }

    @Override
    public void deleteMarket(Long id) {
        log.warn("Deleting market with ID: {}", id);
        Market market = marketRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Market", "id", id));

        // --- NEW Dependency Checks ---
        boolean usedInData = marketDataRepository.existsByMarketId(id);
        boolean usedInAlerts = alertConfigRepository.existsByMarketId(id);

        if (usedInData || usedInAlerts) {
            String references = (usedInData ? "MarketData" : "") + (usedInData && usedInAlerts ? " and " : "") + (usedInAlerts ? "AlertConfiguration" : "");
            log.error("Attempted to delete Market ID {} which is still in use by {}.", id, references);
            throw new DataIntegrityViolationException("Cannot delete Market ID " + id + " as it is currently referenced by " + references + " records.");
        }
        // --- End Checks ---

        marketRepository.delete(market);
        log.info("Market deleted successfully for ID: {}", id);
    }



    @Override
    @Transactional(readOnly = true)
    public List<MarketDto> getAllMarketsList() {
        log.debug("Fetching list of all markets");
        List<Market> markets = marketRepository.findAll(Sort.by("name")); // Fetch all, sort by name
        return marketMapper.toDtoList(markets); // Use existing mapper
    }


    @Override
    @Transactional(readOnly = true)
    public List<MarketInfo> getLocalMarketsForUser(Long userId) {
        log.debug("Fetching local markets for user ID: {}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        String userRegion = user.getRegion();

        List<Market> markets;
        if (userRegion != null && !userRegion.isBlank()) {
            log.debug("User region is '{}', fetching markets for this region.", userRegion);
            // Fetch markets matching the user's region
            markets = marketRepository.findByRegion(userRegion, Sort.by("name")); // Add findByRegion to repo
        } else {
            // Fallback: If user has no region, return all markets or a default set?
            log.warn("User ID {} has no region assigned. Returning all markets.", userId);
            markets = marketRepository.findAll(Sort.by("name"));
        }
        return marketMapper.toMarketInfoList(markets);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MarketInfo> getLocalMarketsForUser(Long userId, Pageable pageable) { // <<< UPDATED SIGNATURE
        log.debug("Fetching local markets for user ID: {}, pageable: {}", userId, pageable);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        String userRegion = user.getRegion();

        Page<Market> marketPage;
        if (userRegion != null && !userRegion.isBlank()) {
            log.debug("User region is '{}', fetching markets for this region.", userRegion);
            // Fetch paginated markets matching the user's region
            marketPage = marketRepository.findByRegion(userRegion, pageable); // <<< USE PAGINATED METHOD
        } else {
            // Fallback: If user has no region, return all markets paginated
            log.warn("User ID {} has no region assigned. Returning all markets (paginated).", userId);
            marketPage = marketRepository.findAll(pageable); // <<< USE PAGINATED METHOD
        }
        // Map the Page content to DTOs
        return marketPage.map(marketMapper::toMarketInfo); // <<< USE Page.map
    }


}
