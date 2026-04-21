package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.client.ExternalForecastClient;
import com.agritradeinsights.backend.dto.ExternalForecastRequestDto;
import com.agritradeinsights.backend.dto.ForecastDto;
import com.agritradeinsights.backend.dto.external.PricePredictionRequestDto;
import com.agritradeinsights.backend.dto.external.PricePredictionResponseDto;
import com.agritradeinsights.backend.entity.CropVariety;
import com.agritradeinsights.backend.entity.Forecast;
import com.agritradeinsights.backend.entity.Market; // Keep imports
import com.agritradeinsights.backend.entity.MarketData;
import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.mapper.ForecastMapper;
import com.agritradeinsights.backend.repository.CropVarietyRepository;
import com.agritradeinsights.backend.repository.ForecastRepository;
import com.agritradeinsights.backend.repository.MarketDataRepository;
import com.agritradeinsights.backend.repository.MarketRepository;
import jakarta.annotation.PostConstruct; // Import PostConstruct
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource; // Import ClassPathResource
import org.springframework.core.io.Resource; // Import Resource
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.FileCopyUtils; // Import FileCopyUtils

import java.io.IOException; // Import IOException
import java.io.InputStreamReader; // Import InputStreamReader
import java.io.Reader; // Import Reader
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets; // Import StandardCharsets
import java.time.LocalDate;
import java.util.*; // Import util classes
import java.util.stream.Collectors;
import java.util.stream.Stream; // Import Stream

/**
 * Implementation of the ForecastService.
 * Handles the tiered forecasting logic: External API -> Internal Model -> Latest Saved -> Placeholder.
 */
@Service
@Transactional // Apply transactionality, default is read-write
public class ForecastServiceImpl implements ForecastService {
    private static final Logger log = LoggerFactory.getLogger(ForecastServiceImpl.class);

    // --- Dependencies ---
    @Autowired private ForecastRepository forecastRepository;
    @Autowired private MarketDataRepository marketDataRepository;
    @Autowired private CropVarietyRepository cropVarietyRepository;
    @Autowired private MarketRepository marketRepository;
    @Autowired private ForecastMapper forecastMapper;
    @Autowired private ExternalForecastClient externalForecastClient;
    @Autowired private InternalForecastingEngine internalForecastingEngine;

    // --- Configuration Properties ---
    @Value("${internal.forecast.save.results:false}")
    private boolean saveInternalForecastResults;

    @Value("${latest.data.fallback.enabled:true}")
    private boolean latestDataFallbackEnabled;

    // --- Data loaded from files ---
    private Set<String> validCommodities = new HashSet<>();
    private Set<String> validStates = new HashSet<>();

    /**
     * Loads valid commodity and state names from classpath resources after bean initialization.
     */
    @PostConstruct
    public void loadReferenceData() {
        // Assumes files are in src/main/resources/reference/
        validCommodities = loadSetFromClasspathResource("reference/Classes in commodity_encoder.txt");
        validStates = loadSetFromClasspathResource("reference/yield_list_states.txt");
        log.info("Loaded {} valid commodity names.", validCommodities.size());
        log.info("Loaded {} valid state names.", validStates.size());
    }

    /**
     * Helper method to load lines from a classpath resource into a Set.
     * Expects one item per line. Handles basic cleanup.
     */
    private Set<String> loadSetFromClasspathResource(String path) {
        Resource resource = new ClassPathResource(path);
        Set<String> resultSet = new HashSet<>();
        if (!resource.exists()) {
            log.error("Reference data file not found at classpath: {}. Please ensure the file exists.", path);
            return resultSet; // Return empty set
        }
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            String content = FileCopyUtils.copyToString(reader);
            resultSet = Stream.of(content.split("\\r?\\n")) // Split by newline
                    .map(String::trim) // Trim whitespace
                    .map(s -> s.replaceAll("^['\"]|['\"]$", "")) // Remove surrounding quotes/apostrophes
                    .map(s -> s.replaceAll("^\\W+|\\W+$", "")) // Remove non-word chars from start/end (like leading space from file)
                    .filter(s -> !s.isEmpty()) // Filter out empty lines
                    .collect(Collectors.toSet());
        } catch (IOException e) {
            log.error("Failed to read reference data from classpath: {}", path, e);
        }
        return resultSet;
    }


    // --- Main Orchestration Method ---
    @Override
    @Transactional(readOnly = true)
    public ForecastDto getForecast(Long cropVarietyId, LocalDate targetDate, String location) {
        log.info("Request received for forecast: Variety={}, TargetDate={}, Location={}", cropVarietyId, targetDate, location);

        // 1. Try External Forecast Client (Price Prediction)
        Optional<ForecastDto> externalForecastOpt = tryExternalPricePrediction(cropVarietyId, targetDate, location);
        if (externalForecastOpt.isPresent()) {
            log.info("Using forecast (price) from External API for Variety {}", cropVarietyId);
            // Optional: Save external results if needed
            // try { saveForecastDtoResult(externalForecastOpt.get()); } catch (Exception e) { log.error(...) }
            return externalForecastOpt.get();
        }

        // 2. Try Internal Forecasting Engine (Fallback)
        log.info("External forecast failed or disabled for Variety {}. Trying internal engine.", cropVarietyId);
        Optional<ForecastDto> internalForecastOpt = tryInternalForecast(cropVarietyId, targetDate, location);
        if (internalForecastOpt.isPresent()) {
            log.info("Using forecast from Internal Engine for Variety {}", cropVarietyId);
            if (saveInternalForecastResults) {
                try {
                    saveForecastDtoResult(internalForecastOpt.get());
                } catch (Exception e) {
                    log.error("Failed to save internal forecast result: {}", e.getMessage());
                }
            }
            return internalForecastOpt.get();
        }

        // 3. Try Fallback: Get Latest Existing Forecast
        if (latestDataFallbackEnabled) {
            log.warn("External and Internal forecasting failed for Variety {}. Falling back to latest existing data.", cropVarietyId);
            Optional<Forecast> latestExistingOpt = forecastRepository.findFirstByCropVarietyIdOrderByForecastDateDesc(cropVarietyId);
            if (latestExistingOpt.isPresent()) {
                log.info("Using latest existing forecast (Date: {}) as fallback for Variety {}",
                        latestExistingOpt.get().getForecastDate(), cropVarietyId);
                return forecastMapper.toDto(latestExistingOpt.get());
            }
        } else {
            log.warn("External and Internal forecasting failed for Variety {}. Latest data fallback is disabled.", cropVarietyId);
        }

        // 4. Final Fallback: Placeholder/Unavailable DTO
        log.error("All forecast methods failed for Variety {}. Returning unavailable placeholder.", cropVarietyId);
        return createUnavailableForecastDto(cropVarietyId, targetDate);
    }


    // --- Helper methods for Orchestration ---

    private Optional<ForecastDto> tryExternalPricePrediction(Long cropVarietyId, LocalDate targetDate, String location) {
        Optional<CropVariety> varietyOpt = cropVarietyRepository.findById(cropVarietyId);
        if (varietyOpt.isEmpty()) {
            log.warn("CropVariety not found for ID: {}. Cannot call external API.", cropVarietyId);
            return Optional.empty();
        }
        CropVariety variety = varietyOpt.get();

        // Map internal names to external API names using loaded reference data
        Optional<String> commodityNameOpt = mapVarietyToCommodity(variety.getName());
        Optional<String> stateNameOpt = mapLocationToState(location);

        // Only proceed if both mappings were successful
        if (commodityNameOpt.isEmpty() || stateNameOpt.isEmpty()) {
            log.warn("Mapping failed for variety '{}' or location '{}'. Cannot call external API.", variety.getName(), location);
            return Optional.empty();
        }

        PricePredictionRequestDto requestDto = new PricePredictionRequestDto(
                commodityNameOpt.get(),
                targetDate.toString(), // YYYY-MM-DD
                stateNameOpt.get()
        );

        Optional<PricePredictionResponseDto> responseOpt = externalForecastClient.predictPrice(requestDto);

        // Map response to our internal ForecastDto
        return responseOpt.map(response -> {
            ForecastDto forecastDto = new ForecastDto();
            forecastDto.setCropVarietyId(cropVarietyId); // Use the ID passed to the method
            forecastDto.setCropVarietyName(variety.getName()); // Use name from fetched variety
            // Market info might not be relevant if prediction is state-level
            forecastDto.setForecastDate(LocalDate.now());
            forecastDto.setTargetDate(targetDate);
            forecastDto.setPredictedPrice(response.getPredictedPrice());
            forecastDto.setPredictedVolume(null); // No volume from this endpoint
            forecastDto.setModelUsed("External Python Price Model");
            // forecastDto.setConfidenceScore(...); // If Python API provides it
            return forecastDto;
        });
    }

    private Optional<ForecastDto> tryInternalForecast(Long cropVarietyId, LocalDate targetDate, String location) {
        // ... (Implementation remains the same as before) ...
        LocalDate historyStartDate = targetDate.minusMonths(2);
        List<MarketData> historicalData = marketDataRepository.findAll(
                (root, query, cb) -> cb.and(
                        cb.equal(root.get("cropVariety").get("id"), cropVarietyId),
                        cb.between(root.get("date"), historyStartDate, targetDate.minusDays(1))
                )
        );
        if (historicalData.isEmpty()) {
            log.warn("No historical data found for internal forecast (Variety {})", cropVarietyId);
            return Optional.empty();
        }
        return internalForecastingEngine.generateForecast(cropVarietyId, targetDate, historicalData);
    }

    private ForecastDto createUnavailableForecastDto(Long cropVarietyId, LocalDate targetDate) {
        // ... (Implementation remains the same as before) ...
        String varietyName = cropVarietyRepository.findById(cropVarietyId).map(CropVariety::getName).orElse("Unknown Variety");
        ForecastDto unavailable = new ForecastDto();
        unavailable.setCropVarietyId(cropVarietyId);
        unavailable.setCropVarietyName(varietyName);
        unavailable.setForecastDate(LocalDate.now());
        unavailable.setTargetDate(targetDate);
        unavailable.setModelUsed("Unavailable");
        unavailable.setPredictedPrice(null);
        unavailable.setPredictedVolume(null);
        unavailable.setConfidenceScore(BigDecimal.ZERO);
        return unavailable;
    }

    private void saveForecastDtoResult(ForecastDto dto) {
        // ... (Implementation remains the same as before - needs careful mapping) ...
        log.debug("Saving ForecastDto: {}", dto);
        try {
            Forecast forecastEntity = new Forecast();
            CropVariety variety = cropVarietyRepository.findById(dto.getCropVarietyId())
                    .orElseThrow(() -> new ResourceNotFoundException("CropVariety", "id", dto.getCropVarietyId()));
            forecastEntity.setCropVariety(variety);
            forecastEntity.setForecastDate(dto.getForecastDate() != null ? dto.getForecastDate() : LocalDate.now());
            forecastEntity.setTargetDate(dto.getTargetDate());
            forecastEntity.setPredictedPrice(dto.getPredictedPrice());
            forecastEntity.setPredictedVolume(dto.getPredictedVolume());
            forecastEntity.setModelUsed(dto.getModelUsed());
            forecastEntity.setConfidenceScore(dto.getConfidenceScore());
            forecastRepository.save(forecastEntity);
            log.info("Saved forecast result for Variety {} targeting {}", dto.getCropVarietyId(), dto.getTargetDate());
        } catch (Exception e) {
            log.error("Failed to save forecast result DTO for Variety {}: {}", dto.getCropVarietyId(), e.getMessage(), e);
        }
    }

    // --- Methods for retrieving saved forecasts ---
    @Override
    @Transactional(readOnly = true)
    public List<ForecastDto> getForecastsForVariety(Long varietyId, LocalDate fromTargetDate) {
        // ... (Implementation remains the same as before) ...
        log.debug("Fetching saved forecasts for variety ID: {}, fromTargetDate: {}", varietyId, fromTargetDate);
        if (!cropVarietyRepository.existsById(varietyId)) {
            log.warn("CropVariety not found for ID: {}", varietyId);
            return Collections.emptyList();
        }
        if (fromTargetDate == null) fromTargetDate = LocalDate.now();
        List<Forecast> forecasts = forecastRepository.findByCropVarietyIdAndTargetDateGreaterThanEqualOrderByTargetDateAsc(varietyId, fromTargetDate);
        return forecastMapper.toDtoList(forecasts);
    }

    @Override
    @Transactional
    public ForecastDto saveForecastResult(Forecast forecast) {
        // ... (Implementation remains the same as before) ...
        log.debug("Saving provided Forecast entity for variety ID: {}", forecast.getCropVariety() != null ? forecast.getCropVariety().getId() : "null");
        if (forecast.getCropVariety() == null || forecast.getCropVariety().getId() == null || !cropVarietyRepository.existsById(forecast.getCropVariety().getId())) {
            throw new IllegalArgumentException("Forecast must be associated with a valid existing CropVariety.");
        }
        Forecast savedForecast = forecastRepository.save(forecast);
        log.info("Forecast entity saved successfully with ID: {}", savedForecast.getId());
        return forecastMapper.toDto(savedForecast);
    }


    // --- RESOLVED TODOs: Actual Mapping Logic using loaded Sets ---

    private Optional<String> mapVarietyToCommodity(String varietyName) {
        if (varietyName == null || varietyName.isBlank()) {
            log.warn("Variety name is blank, cannot map to commodity.");
            return Optional.empty();
        }
        String normalizedName = varietyName.trim(); // Basic normalization

        // Check against loaded list (case-sensitive match assumed for now)
        if (validCommodities.contains(normalizedName)) {
            log.debug("Mapped variety '{}' to commodity '{}'", varietyName, normalizedName);
            return Optional.of(normalizedName);
        } else {
            // Attempt to find a match ignoring case as a fallback
            Optional<String> matchedCommodity = validCommodities.stream()
                    .filter(c -> c.equalsIgnoreCase(normalizedName))
                    .findFirst();
            if(matchedCommodity.isPresent()) {
                log.warn("Mapped variety '{}' to commodity '{}' using case-insensitive match.", varietyName, matchedCommodity.get());
                return matchedCommodity;
            }

            log.error("Variety name '{}' (normalized: '{}') not found in valid commodity list ({}} entries). Cannot call external API.",
                    varietyName, normalizedName, validCommodities.size());
            return Optional.empty();
        }
    }

    private Optional<String> mapLocationToState(String location) {
        if (location == null || location.isBlank()) {
            log.warn("Location is blank, cannot map to state.");
            return Optional.empty();
        }
        String normalizedLocation = location.trim(); // Basic normalization

        // TODO: Enhance this if 'location' isn't directly a state name from the request.
        // You might need to look up the user's profile, or associated Market data if available.
        // For now, we assume 'location' directly corresponds to a state name.

        // Check against loaded list (case-sensitive match assumed for now)
        if (validStates.contains(normalizedLocation)) {
            log.debug("Mapped location '{}' to state '{}'", location, normalizedLocation);
            return Optional.of(normalizedLocation);
        } else {
            // Attempt case-insensitive match
            Optional<String> matchedState = validStates.stream()
                    .filter(s -> s.equalsIgnoreCase(normalizedLocation))
                    .findFirst();
            if (matchedState.isPresent()) {
                log.warn("Mapped location '{}' to state '{}' using case-insensitive match.", location, matchedState.get());
                return matchedState;
            }
            log.error("Location '{}' (normalized: '{}') not found in valid state list ({} entries). Cannot call external API.",
                    location, normalizedLocation, validStates.size());
            return Optional.empty();
        }
    }
}
