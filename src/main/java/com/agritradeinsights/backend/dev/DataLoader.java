package com.agritradeinsights.backend.dev;

import com.agritradeinsights.backend.client.ExternalForecastClient;
import com.agritradeinsights.backend.dto.CropRecommendationDto;
import com.agritradeinsights.backend.dto.YieldRecommendationRequestDto;
import com.agritradeinsights.backend.dto.external.PricePredictionRequestDto;
import com.agritradeinsights.backend.dto.external.PricePredictionResponseDto;
import com.agritradeinsights.backend.entity.*;
import com.agritradeinsights.backend.entity.enums.*;
import com.agritradeinsights.backend.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.FileCopyUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
@Profile("dev")
@Transactional
public class DataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    // --- File Paths ---
    private static final String CROP_YIELD_CSV_PATH = "reference/Agriculture_Historic.csv";
    private static final String CROP_VARIETY_MAPPING_JSON_PATH = "reference/cropVarietyMapping.json"; // Your new JSON file

    // Source Tags
    private static final String YIELD_DATA_SOURCE_TAG = "Yield CSV Import";
    private static final String FORECASTED_PRICE_SOURCE_TAG = "Forecasted Price Data";
    private static final String AGGREGATED_PRICE_FOR_PRODUCTION_SOURCE_TAG_SUFFIX = " (Aggregated for Production)";

    // Reference files for model validation
    private static final String COMMODITY_ENCODER_CLASSES_PATH = "reference/Classes in commodity_encoder.txt";
    private static final String YIELD_MODEL_STATES_PATH = "reference/yield_list_states.txt";
    private static final String YIELD_MODEL_DISTRICTS_PATH = "reference/yield_list_districts.txt";
    private static final String YIELD_MODEL_GENERAL_LIST_PATH = "reference/yield_list.txt";

    // Constants for controlling mock/API data generation
    private static final long MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING = 5000; // Keep this for testing
    private static final int MAX_PRICE_FORECAST_VARIETY_COMBINATIONS = 30;
    private static final int MAX_PRICE_FORECAST_MARKET_COMBINATIONS_PER_VARIETY = 2;
    private static final int PRICE_FORECAST_DAYS_AHEAD = 7; // For loadForecastedPriceMarketData (future dates)
    private static final int NUM_MINIMAL_USERS = 4;
    private static final int NUM_CONTENT_INSIGHTS = 2;
    private static final int NUM_ALERTS_PER_USER = 1;
    private static final int NUM_USER_REQUESTS_PER_USER = 1;
    private static final int NUM_OPERATIONAL_ALERTS = 2;
    private static final int FORECAST_TABLE_COUNT_THRESHOLD = 10;
    private static final int MAX_FORECAST_TABLE_API_COMBINATIONS = 5;
    private static final int FORECAST_TABLE_DAYS_AHEAD = 5;
    private static final int MAX_YIELD_RECOMMENDATION_LOCATIONS = 3;
    private static final int YIELD_RECOMMENDATION_YEAR_OFFSET = 0;


    // Caches

    private final Map<String, Crop> cropCache = new ConcurrentHashMap<>();
    private final Map<String, CropVariety> cropVarietyCache = new ConcurrentHashMap<>(); // Key: "cropId_varietyNameLower"
    private final Map<String, Market> marketCache = new ConcurrentHashMap<>();
    private final Map<String, Unit> unitCache = new ConcurrentHashMap<>();
    private final Set<String> regionsFromCsv = new HashSet<>(); // Stores original case regions from CSV
    private final Set<String> problematicCommoditiesDuringRun = new HashSet<>();
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private CropRepository cropRepository;
    @Autowired
    private CropVarietyRepository cropVarietyRepository;
    @Autowired
    private MarketRepository marketRepository;
    @Autowired
    private UnitRepository unitRepository;
    @Autowired
    private MarketDataRepository marketDataRepository;
    @Autowired
    private ForecastRepository forecastRepository;
    @Autowired
    private ExternalForecastClient externalForecastClient;
    @Autowired
    private ContentInsightRepository contentInsightRepository;
    @Autowired
    private SettingRepository settingRepository;
    @Autowired
    private AlertConfigurationRepository alertConfigurationRepository;
    @Autowired
    private UserRequestRepository userRequestRepository;
    @Autowired
    private OperationalAlertRepository operationalAlertRepository;
    @Autowired
    private YieldRecommendationRepository yieldRecommendationRepository;
    @Autowired
    private ObjectMapper objectMapper; // For JSON parsing
    @Value("${external.forecast.api.enabled:false}")
    private boolean externalApiEnabled;
    private Set<String> validCommoditiesForPriceModel; // Stores cleaned (trimmed, quotes removed) & uppercased commodities, PARENTHESES PRESERVED
    private Set<String> validStatesForYieldModel;      // Stores main names, cleaned & uppercased
    private Set<String> validDistrictsForYieldModel;   // Stores main names, cleaned & uppercased
    private Set<String> validCropsForYieldModel;       // Stores main names, cleaned & uppercased
    private Set<String> validSeasonsForYieldModel;     // Stores main names, cleaned & uppercased
    private Map<String, List<String>> csvCropToModelVarietiesMap; // To store JSON mapping

    @PostConstruct
    public void initReferenceData() {
        log.info("Initializing reference data sets for DataLoader...");
        validCommoditiesForPriceModel = loadSetFromClasspathResource(COMMODITY_ENCODER_CLASSES_PATH, false, true);
        validStatesForYieldModel = loadSetFromClasspathResource(YIELD_MODEL_STATES_PATH, true, true);
        validDistrictsForYieldModel = loadSetFromClasspathResource(YIELD_MODEL_DISTRICTS_PATH, true, true);
        parseYieldListFile(YIELD_MODEL_GENERAL_LIST_PATH);
        log.info("Reference data loaded. PriceCommodities:{}, YieldStates:{}, YieldDistricts:{}, YieldCrops:{}, YieldSeasons:{}", safeSize(validCommoditiesForPriceModel), safeSize(validStatesForYieldModel), safeSize(validDistrictsForYieldModel), safeSize(validCropsForYieldModel), safeSize(validSeasonsForYieldModel));
        if (log.isDebugEnabled() && validSeasonsForYieldModel != null) {
            log.debug("Valid Seasons for Yield Model (uppercased, underscore): {}", String.join(" | ", validSeasonsForYieldModel));
        }
    }


    private int safeSize(Collection<?> c) {
        return c == null ? 0 : c.size();
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("--- AgriTradeInsights DataLoader (Dev Profile) Starting ---");
        Instant startTime = Instant.now();
        clearCaches(); // Clears problematicCommoditiesDuringRun as well

        Map<ERole, Role> roles = loadRoles();
        loadUnits();
        loadCropVarietyJsonMapping(); // Load JSON mapping

        if (externalApiEnabled) {
            preFilterProblematicCommodities(); // Identify problematic commodities first
            removeDataForProblematicCommodities(); // <<< NEW: Clean up based on pre-filter
        }

        // Now, the main data loading proceeds.
        // Problematic commodities are already flagged and their old data (if any) removed.
        loadCropYieldDataFromCsv(); // Will use problematicCommoditiesDuringRun for skipping API calls
        loadSpecificVarietiesFromJsonMapping(); // Will re-create specific varieties if they were deleted, but that's fine.

        if (externalApiEnabled) {
            loadForecastedPriceMarketDataForFutureOrUncovered(); // Will skip API calls for problematic commodities
            if (yieldRecommendationRepository.countByRecommendationFetchDate(LocalDate.now()) == 0) {
                loadYieldRecommendationsFromApi(); // This typically doesn't depend on the problematic commodity list directly
            } else {
                log.info("Yield recommendations for today already loaded. Skipping.");
            }
        } else {
            log.warn("External API disabled. Skipping forecasted prices and yield recommendations.");
        }

        Map<Long, User> users = userRepository.findAll().stream().collect(Collectors.toMap(User::getId, Function.identity()));
        if (users.isEmpty() && !roles.isEmpty()) {
            users = loadMinimalUsers(roles);
        }
        Map<Long, CropVariety> allVarieties = cropVarietyRepository.findAll().stream().collect(Collectors.toMap(CropVariety::getId,Function.identity()));
        Map<Long, Market> allMarkets = marketRepository.findAll().stream().collect(Collectors.toMap(Market::getId, Function.identity()));
        loadNonCropRelatedMockData(users, allVarieties, allMarkets);

        if (externalApiEnabled && forecastRepository.count()<FORECAST_TABLE_COUNT_THRESHOLD && !allVarieties.isEmpty() && !allMarkets.isEmpty()) {
            loadForecastsTableDataViaApi(allVarieties, allMarkets);
        } else if (externalApiEnabled) {
            log.info("'forecasts' table count ({}) sufficient or missing base data. Skipping.", forecastRepository.count());
        }
        log.info("--- DataLoader finished in {}ms ---", ChronoUnit.MILLIS.between(startTime, Instant.now()));
    }

    private void loadCropVarietyJsonMapping() {
        log.info("Loading CSV crop to model variety JSON mapping from: {}", CROP_VARIETY_MAPPING_JSON_PATH);
        Resource resource = new ClassPathResource(CROP_VARIETY_MAPPING_JSON_PATH);
        if (!resource.exists()) {
            log.error("CRITICAL: JSON mapping file MISSING: {}. Price aggregation will be significantly affected.", CROP_VARIETY_MAPPING_JSON_PATH);
            csvCropToModelVarietiesMap = Collections.emptyMap(); return;
        }
        try (InputStream is = resource.getInputStream()) {
            csvCropToModelVarietiesMap = objectMapper.readValue(is, new TypeReference<Map<String, List<String>>>() {});
            log.info("Successfully loaded {} CSV crop to model variety mappings from JSON.", csvCropToModelVarietiesMap.size());
        } catch (IOException e) {
            log.error("Error reading/parsing JSON mapping file {}: {}", CROP_VARIETY_MAPPING_JSON_PATH, e.getMessage(), e);
            csvCropToModelVarietiesMap = Collections.emptyMap();
        }
    }


    private void removeDataForProblematicCommodities() {
        if (problematicCommoditiesDuringRun.isEmpty()) {
            log.info("No problematic commodities identified in pre-filter. No cleanup needed.");
            return;
        }
        log.warn("Found {} problematic commodities from pre-filter. Proceeding to remove their related data.", problematicCommoditiesDuringRun.size());

        int varietiesDeleted = 0;
        int marketDataDeleted = 0;
        int forecastsDeleted = 0;
        // int alertConfigsDeleted = 0; // Uncomment if cleaning alert configs

        for (String problematicCommodityNameUpper : problematicCommoditiesDuringRun) {
            // Find CropVariety entities whose normalized name matches the problematic commodity.
            // This requires iterating through all varieties if no direct lookup by normalized name exists.
            // For simplicity, we assume CropVariety names are stored in a way that allows this.
            // If CropVariety.name is stored as "Arhar (Whole)", and problematicCommodityNameUpper is "ARHAR (WHOLE)"
            List<CropVariety> varietiesToRemove = cropVarietyRepository.findAll().stream()
                    .filter(cv -> {
                        String normalizedCvName = normalizeReferenceValue(cv.getName(), false, true); // preserve parentheses, toUpper
                        return problematicCommodityNameUpper.equals(normalizedCvName);
                    })
                    .collect(Collectors.toList());

            if (varietiesToRemove.isEmpty()) {
                log.warn("Problematic commodity '{}' did not match any existing CropVariety for deletion. This might be okay if it was never created.", problematicCommodityNameUpper);
            }

            for (CropVariety variety : varietiesToRemove) {
                log.warn("Deleting data for problematic CropVariety: '{}' (ID: {}), which corresponds to commodity: '{}'",
                        variety.getName(), variety.getId(), problematicCommodityNameUpper);

                // Delete dependent MarketData
                List<MarketData> mdToDelete = marketDataRepository.findAllByCropVariety(variety); // Requires findAllByCropVariety in repo
                if (!mdToDelete.isEmpty()) {
                    log.warn("Deleting {} MarketData entries linked to problematic variety ID: {}", mdToDelete.size(), variety.getId());
                    marketDataRepository.deleteAll(mdToDelete); // Or use deleteAllByCropVariety
                    marketDataDeleted += mdToDelete.size();
                }

                // Delete dependent Forecasts
                List<Forecast> fToDelete = forecastRepository.findAllByCropVariety(variety); // Requires findAllByCropVariety in repo
                if (!fToDelete.isEmpty()) {
                    log.warn("Deleting {} Forecast entries linked to problematic variety ID: {}", fToDelete.size(), variety.getId());
                    forecastRepository.deleteAll(fToDelete); // Or use deleteAllByCropVariety
                    forecastsDeleted += fToDelete.size();
                }

                // Optional: Delete AlertConfigurations
                // List<AlertConfiguration> acToDelete = alertConfigurationRepository.findAllByCropVariety(variety);
                // if (!acToDelete.isEmpty()) {
                //    log.warn("Deleting {} AlertConfiguration entries linked to problematic variety ID: {}", acToDelete.size(), variety.getId());
                //    alertConfigurationRepository.deleteAll(acToDelete);
                //    alertConfigsDeleted += acToDelete.size();
                // }

                // Finally, delete the CropVariety itself
                cropVarietyRepository.delete(variety);
                cropVarietyCache.values().remove(variety); // Also remove from cache if present
                varietiesDeleted++;
                log.warn("Deleted CropVariety: '{}' (ID: {})", variety.getName(), variety.getId());
            }
        }
        log.info("Cleanup for problematic commodities completed. Deleted: {} CropVarieties, {} MarketData entries, {} Forecast entries.",
                varietiesDeleted, marketDataDeleted, forecastsDeleted);
    }



    private void clearCaches() {
        cropCache.clear();
        cropVarietyCache.clear();
        marketCache.clear();
        unitCache.clear();
        regionsFromCsv.clear();
        problematicCommoditiesDuringRun.clear(); // Clear for this run
        log.debug("All DataLoader caches cleared, including problematic commodities for this run.");
    }
    private Map<ERole, Role> loadRoles() {
        Map<ERole, Role> roleMap = new HashMap<>();
        if (roleRepository.count() == 0) {
            log.info("Loading default roles...");
            for (ERole rName : ERole.values()) {
                Role r = new Role(rName);
                roleRepository.save(r);
                roleMap.put(rName, r);
            }
            log.info("Loaded {} roles.", roleMap.size());
        } else {
            roleRepository.findAll().forEach(r -> roleMap.put(r.getName(), r));
        }
        return roleMap;
    }

    private void loadUnits() {
        if (unitRepository.count() == 0) {
            log.info("Loading standard units...");
            unitRepository.saveAll(List.of(new Unit("Tonne", "t"), new Unit("Hectare", "ha"), new Unit("Quintal", "qtl"), new Unit("Kilogram", "kg"), new Unit("INR", "₹")));
        }
        unitRepository.findAll().forEach(u -> unitCache.put(u.getName().toLowerCase(), u));
        log.info("Unit cache populated with {} units.", unitCache.size());
    }

    private Unit getOrCreateUnit(String name, String abbr) {
        return unitCache.computeIfAbsent(name.toLowerCase(), k -> unitRepository.findByNameIgnoreCase(name).orElseGet(() -> {
            log.info("Unit '{}' not found. Creating: {} ({})", name, name, abbr);
            return unitRepository.save(new Unit(name, abbr));
        }));
    }

    private Crop getOrCreateCrop(String cropNameCsv) {
        String mainNameDb = normalizeReferenceValue(cropNameCsv, true, false);
        String cacheKey = mainNameDb.toLowerCase();
        if (!StringUtils.hasText(mainNameDb)) {
            log.warn("Empty main crop name from CSV value: '{}'", cropNameCsv);
            return null;
        }
        return cropCache.computeIfAbsent(cacheKey, k -> cropRepository.findByNameIgnoreCase(mainNameDb).orElseGet(() -> {
            log.info("Crop (main name) '{}' (from CSV:'{}') creating new entry.", mainNameDb, cropNameCsv);
            Crop nc = new Crop(mainNameDb, "Crop from CSV: " + mainNameDb, "From CSV");
            nc.setImageUrl("https://placehold.co/100x100/E0E0E0/616161?text=" + mainNameDb.replace(" ", "+").replace("/", "-"));
            return cropRepository.save(nc);
        }));
    }

    private CropVariety getOrCreateGenericCropVariety(Crop crop) {
        if (crop == null) {
            log.warn("Null crop for generic variety.");
            return null;
        }
        String genVarName = crop.getName() + " (General)";
        String cacheKey = crop.getId() + "_" + genVarName.toLowerCase();
        return cropVarietyCache.computeIfAbsent(cacheKey, k -> cropVarietyRepository.findByCropAndNameIgnoreCase(crop, genVarName).orElseGet(() -> {
            log.info("Creating generic variety '{}' for crop '{}'", genVarName, crop.getName());
            return cropVarietyRepository.save(new CropVariety(genVarName, "General variety for " + crop.getName(), crop));
        }));
    }

    private CropVariety getOrCreateSpecificCropVariety(Crop parentCrop, String varietyNameFromJson) {
        if (parentCrop == null || !StringUtils.hasText(varietyNameFromJson)) {
            return null;
        }
        String specificVarietyName = varietyNameFromJson.trim();
        String cacheKey = parentCrop.getId() + "_" + specificVarietyName.toLowerCase();
        return cropVarietyCache.computeIfAbsent(cacheKey, k -> cropVarietyRepository.findByCropAndNameIgnoreCase(parentCrop, specificVarietyName).orElseGet(() -> {
            log.info("Creating specific variety '{}' (from JSON) for crop '{}'", specificVarietyName, parentCrop.getName());
            return cropVarietyRepository.save(new CropVariety(specificVarietyName, "Specific variety from JSON map for " + parentCrop.getName(), parentCrop));
        }));
    }


    private Market getOrCreateMarket(String stateCsv, String districtCsv) {
        String stateDb = normalizeReferenceValue(stateCsv, true, false);
        String distDb = normalizeReferenceValue(districtCsv, true, false);
        if (!StringUtils.hasText(stateDb) || !StringUtils.hasText(distDb)) {
            return null;
        }
        String mktName = distDb + " (" + stateDb + ") - Yield Data";
        String cacheKey = (stateDb.toLowerCase() + "_" + distDb.toLowerCase() + "_" + mktName.toLowerCase()).replaceAll("\\s+", "_");
        return marketCache.computeIfAbsent(cacheKey, k -> marketRepository.findByNameAndRegionAndLocation(mktName, stateDb, distDb).orElseGet(() -> {
            log.info("Creating Market (CSV yield): N='{}', R='{}', L='{}'", mktName, stateDb, distDb);
            return marketRepository.save(new Market(mktName, distDb, stateDb, "Yield Data Aggregation Point"));
        }));
    }

    private Optional<BigDecimal> getAggregatedPriceAndCreateIndividualPriceEntries(Crop parentCsvCrop, Market market, LocalDate date, Unit priceUnit, Integer cropYearForPriceEntry, Season seasonForPriceEntry) {

        if (!externalApiEnabled) {
            log.trace("External API disabled, cannot fetch prices for aggregation for crop: {}", parentCsvCrop.getName());
            return Optional.empty();
        }
        if (csvCropToModelVarietiesMap == null || csvCropToModelVarietiesMap.isEmpty()) {
            log.warn("CSV Crop to Model Varieties Map is not loaded. Cannot aggregate price for crop: {}", parentCsvCrop.getName());
            return Optional.empty();
        }

        // Get the main name of the parent CSV crop (e.g., "Arhar/Tur") to use as a key in the JSON map
        String csvCropNameKey = parentCsvCrop.getName();
        List<String> specificVarietyNamesFromJson = csvCropToModelVarietiesMap.get(csvCropNameKey);

        if (specificVarietyNamesFromJson == null || specificVarietyNamesFromJson.isEmpty()) {
            log.trace("No specific varieties found in JSON mapping for CSV crop key: '{}'. Cannot aggregate price.", csvCropNameKey);
            return Optional.empty();
        }

        List<BigDecimal> successfulPrices = new ArrayList<>();
        List<MarketData> priceEntriesToSave = new ArrayList<>();
        int mappableVarietiesAttempted = 0;
        int varietiesThatBecameProblematicThisCall = 0;

        for (String varietyNameFromJson : specificVarietyNamesFromJson) {
            // Ensure the specific CropVariety entity exists or is created
            CropVariety specificVariety = getOrCreateSpecificCropVariety(parentCsvCrop, varietyNameFromJson);
            if (specificVariety == null) {
                log.warn("Failed to get/create specific variety for '{}' under crop '{}'. Skipping price fetch.", varietyNameFromJson, parentCsvCrop.getName());
                continue;
            }

            // Try to map this specific variety name (from JSON) to a model commodity
            Optional<String> commodityOpt = mapVarietyToModelCommodity(specificVariety.getName());
            if (commodityOpt.isEmpty()) {
                log.warn("Could not map specific variety '{}' (from JSON for CSV crop '{}') to a known price model commodity. Skipping price fetch for it.", specificVariety.getName(), csvCropNameKey);
                continue; // This specific variety name from JSON is not a valid commodity
            }
            String commodity = commodityOpt.get();
            mappableVarietiesAttempted++;

            if (problematicCommoditiesDuringRun.contains(commodity)) {
                log.warn("Skipping API call for commodity '{}' (from variety '{}') as it was pre-flagged or previously failed as problematic.", commodity, specificVariety.getName());
                varietiesThatBecameProblematicThisCall++; // Count it as problematic for this parent crop's aggregation
                continue;
            }

            String stateForApi = normalizeReferenceValue(market.getRegion(), true, true); // Main name, uppercase
            PricePredictionRequestDto requestDto = new PricePredictionRequestDto(commodity, date.toString(), stateForApi);
            try {
                log.debug("API Call for Aggregation: Commodity='{}', Date='{}', State='{}' (from Variety='{}')", commodity, date, stateForApi, specificVariety.getName());
                Optional<PricePredictionResponseDto> responseOpt = externalForecastClient.predictPrice(requestDto);

                if (responseOpt.isPresent() && responseOpt.get().getPredictedPrice() != null) {
                    BigDecimal price = responseOpt.get().getPredictedPrice();
                    successfulPrices.add(price);

                    // Create and store individual MarketData entry for this specific variety's price
                    MarketData priceEntry = new MarketData();
                    priceEntry.setCropVariety(specificVariety); // Link to SPECIFIC variety
                    priceEntry.setMarket(market);
                    priceEntry.setDate(date);
                    priceEntry.setDataType(MarketDataType.PRICE);
                    priceEntry.setPrice(price);
                    priceEntry.setUnit(priceUnit);
                    priceEntry.setSource(FORECASTED_PRICE_SOURCE_TAG);
                    priceEntry.setCropYear(cropYearForPriceEntry); // Context from parent PRODUCTION record
                    priceEntry.setSeason(seasonForPriceEntry);   // Context from parent PRODUCTION record
                    priceEntriesToSave.add(priceEntry);
                } else {
                    log.warn("API call for price of specific variety '{}' (commodity '{}') for market '{}', date '{}' returned no price or null price.", specificVariety.getName(), commodity, market.getName(), date);
                    // This isn't necessarily a "problematic commodity" error, just no price.
                }
            } catch (WebClientResponseException e) {
                String errorBody = e.getResponseBodyAsString();
                if (errorBody != null && errorBody.toLowerCase().contains("commodity") && errorBody.toLowerCase().contains("not found")) {
                    log.error("PYTHON API ERROR for commodity '{}' (from variety '{}'): Commodity not found by Python model. Adding to problematic list for this run. Error: {}", commodity, specificVariety.getName(), errorBody.substring(0, Math.min(errorBody.length(), 150)));
                    problematicCommoditiesDuringRun.add(commodity);
                    varietiesThatBecameProblematicThisCall++;
                } else {
                    log.error("API error fetching price for specific variety '{}' (commodity '{}'): Status {}, Body {}", specificVariety.getName(), commodity, e.getStatusCode(), errorBody.substring(0, Math.min(errorBody.length(), 150)));
                    // Consider if other WebClientResponseExceptions should also mark commodity as problematic or just log
                }
            } catch (Exception e) {
                log.error("Generic error fetching price for specific variety '{}' (commodity '{}'): {}", specificVariety.getName(), commodity, e.getMessage(), e);
            }
        }

        if (!priceEntriesToSave.isEmpty()) {
            marketDataRepository.saveAll(priceEntriesToSave);
            log.info("Saved {} individual PRICE MarketData entries during aggregation for CSV crop '{}', market '{}', date '{}'.", priceEntriesToSave.size(), csvCropNameKey, market.getName(), date);
        }

        // If all varieties that were initially mappable to a commodity ended up being problematic or failed, then no aggregate.
        if (mappableVarietiesAttempted > 0 && mappableVarietiesAttempted == varietiesThatBecameProblematicThisCall && successfulPrices.isEmpty()) {
            log.warn("All {} mappable specific varieties for CSV crop '{}' became problematic or failed API calls. No aggregate price possible.", mappableVarietiesAttempted, csvCropNameKey);
            return Optional.empty();
        }

        if (successfulPrices.isEmpty()) {
            log.warn("No successful prices obtained for any specific variety of CSV crop '{}'. Cannot aggregate price.", csvCropNameKey);
            return Optional.empty();
        }

        BigDecimal sum = successfulPrices.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal averagePrice = sum.divide(BigDecimal.valueOf(successfulPrices.size()), 2, RoundingMode.HALF_UP);
        log.info("Aggregated average price for CSV crop '{}', market '{}', date '{}' is: {} from {} prices.", csvCropNameKey, market.getName(), date, averagePrice, successfulPrices.size());
        return Optional.of(averagePrice);
    }

    private void preFilterProblematicCommodities() {
        log.info("Starting pre-filter for problematic commodities...");
        if (!externalApiEnabled) { log.info("Pre-filter: External API disabled."); return; }
        if (csvCropToModelVarietiesMap == null || csvCropToModelVarietiesMap.isEmpty()) { log.warn("Pre-filter: JSON map not loaded."); return; }
        if (validStatesForYieldModel == null || validStatesForYieldModel.isEmpty()) { log.warn("Pre-filter: No valid states."); return; }

        String testState = validStatesForYieldModel.iterator().next(); LocalDate testDate = LocalDate.now();
        Set<String> uniqueCommoditiesToTest = new HashSet<>();
        csvCropToModelVarietiesMap.values().forEach(varList -> varList.forEach(varName -> mapVarietyToModelCommodity(varName.trim()).ifPresent(uniqueCommoditiesToTest::add)));

        if (uniqueCommoditiesToTest.isEmpty()) { log.info("Pre-filter: No valid commodities from JSON to test."); return; }
        log.info("Pre-filter: Testing {} unique commodities from JSON map.", uniqueCommoditiesToTest.size());
        int newlyFoundProblematic = 0;
        for (String commodity : uniqueCommoditiesToTest) {
            PricePredictionRequestDto requestDto = new PricePredictionRequestDto(commodity, testDate.toString(), testState);
            try {
                log.trace("Pre-filter: Test API call for commodity: '{}'", commodity);
                externalForecastClient.predictPrice(requestDto);
                log.trace("Pre-filter: Test call for '{}' successful or no specific error.", commodity);
            } catch (WebClientResponseException e) {
                String errorBody = e.getResponseBodyAsString().toLowerCase();
                log.warn("Pre-filter: API call for '{}' -> HTTP {}. Body: {}", commodity, e.getStatusCode(), errorBody.substring(0, Math.min(errorBody.length(), 100)));
                if (e.getStatusCode().is4xxClientError() && errorBody.contains("commodity") && (errorBody.contains("not found") || errorBody.contains("invalid"))) {
                    log.error("Pre-filter: Commodity '{}' FLAGGED problematic by API: {}", commodity, errorBody.substring(0, Math.min(errorBody.length(), 100)));
                    problematicCommoditiesDuringRun.add(commodity);
                    newlyFoundProblematic++;
                }
            } catch (Exception e) {
                log.warn("Pre-filter: Test call for '{}' -> Generic Exception: {}. Not flagging.", commodity, e.getMessage());
            }
        }
        log.info("Pre-filter completed. Identified {} new problematic commodities.", newlyFoundProblematic);
    }


    private void loadCropYieldDataFromCsv() {
        if (marketDataRepository.existsBySource(YIELD_DATA_SOURCE_TAG)) {
            log.info("Crop yield data (source: '{}') already loaded. Skipping.", YIELD_DATA_SOURCE_TAG);
            return;
        }
        Resource resource = new ClassPathResource(CROP_YIELD_CSV_PATH);
        if (!resource.exists()) {
            log.error("CRITICAL: Crop yield CSV file not found: {}", CROP_YIELD_CSV_PATH);
            return;
        }

        Unit productionUnit = getOrCreateUnit("Tonne", "t");
        Unit areaUnit = getOrCreateUnit("Hectare", "ha");
        Unit priceUnitForAgg = getOrCreateUnit("INR", "₹"); // Unit for the aggregated price

        List<MarketData> productionMarketDataBatch = new ArrayList<>(200); // Batch for PRODUCTION records
        long recordsProcessedCounter = 0;
        long successfullySavedProdRecords = 0;
        long skippedProdRecordsDueToNoPrice = 0;
        long failedRecordsCounter = 0;

        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8); CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).setTrim(true).setIgnoreEmptyLines(true).build())) {
            log.info("Starting original crop yield data loading from CSV: {}. Max test records: {}", CROP_YIELD_CSV_PATH, MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING > 0 ? MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING : "ALL");

            for (CSVRecord csvRecord : csvParser) {
                if (MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING > 0 && recordsProcessedCounter >= MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING) {
                    log.info("Reached testing limit of {} CSV records. Stopping CSV processing.", MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING);
                    break;
                }
                recordsProcessedCounter++;

                try {
                    String stateVal = csvRecord.get("state");
                    String districtVal = csvRecord.get("district");
                    String cropNameCsv = csvRecord.get("crop");
                    String cropYearStr = csvRecord.get("crop_year");
                    String seasonStrCsv = csvRecord.get("season");

                    if (!Stream.of(stateVal, districtVal, cropNameCsv, cropYearStr, seasonStrCsv).allMatch(StringUtils::hasText)) {
                        log.warn("Record #{} (CSV row {}) skipped: Missing essential identifying information.", recordsProcessedCounter, csvRecord.getRecordNumber());
                        failedRecordsCounter++;
                        continue;
                    }
                    validateCsvRowAgainstModelReferences(csvRecord, stateVal, districtVal, cropNameCsv, seasonStrCsv);
                    regionsFromCsv.add(normalizeReferenceValue(stateVal, true, false));

                    Crop parentCsvCrop = getOrCreateCrop(cropNameCsv);
                    if (parentCsvCrop == null) {
                        failedRecordsCounter++;
                        continue;
                    }
                    CropVariety genericCropVariety = getOrCreateGenericCropVariety(parentCsvCrop);
                    if (genericCropVariety == null) {
                        failedRecordsCounter++;
                        continue;
                    }
                    Market market = getOrCreateMarket(stateVal, districtVal);
                    if (market == null) {
                        failedRecordsCounter++;
                        continue;
                    }

                    Integer cropYearNum = parseInteger(cropYearStr);
                    Season seasonEnum = parseSeason(seasonStrCsv);
                    LocalDate marketDataDate = deriveDateFromSeason(cropYearNum, seasonEnum);

                    if (cropYearNum == null || seasonEnum == Season.UNKNOWN || marketDataDate == null) {
                        log.warn("Record #{} (CSV row {}) for crop '{}' skipped due to invalid year/season. YearStr:'{}',SeasonStr:'{}'(Parsed:{})", recordsProcessedCounter, csvRecord.getRecordNumber(), cropNameCsv, cropYearStr, seasonStrCsv, seasonEnum);
                        failedRecordsCounter++;
                        continue;
                    }

                    // --- Attempt to get aggregated price and create individual PRICE entries ---
                    Optional<BigDecimal> aggregatedPriceOpt = getAggregatedPriceAndCreateIndividualPriceEntries(parentCsvCrop, market, marketDataDate, priceUnitForAgg, cropYearNum, seasonEnum);

                    if (aggregatedPriceOpt.isPresent()) {
                        MarketData md = new MarketData();
                        md.setCropVariety(genericCropVariety); // PRODUCTION data linked to GENERIC variety
                        md.setMarket(market);
                        md.setCropYear(cropYearNum);
                        md.setSeason(seasonEnum);
                        md.setDate(marketDataDate);
                        md.setDataType(MarketDataType.PRODUCTION);
                        md.setSource(YIELD_DATA_SOURCE_TAG + AGGREGATED_PRICE_FOR_PRODUCTION_SOURCE_TAG_SUFFIX); // Mark that price is aggregated
                        md.setArea(parseBigDecimal(csvRecord.get("area")));
                        md.setAreaUnit(areaUnit);
                        md.setVolume(parseBigDecimal(csvRecord.get("production")));
                        md.setUnit(productionUnit);
                        md.setActualYield(parseBigDecimal(csvRecord.get("yield")));
                        md.setPrice(aggregatedPriceOpt.get()); // Set aggregated price
                        md.setPriceUnit(priceUnitForAgg);      // Set unit for this price

                        productionMarketDataBatch.add(md);
                        successfullySavedProdRecords++;
                    } else {
                        log.warn("PRODUCTION Record #{} (CSV row {}) for crop '{}', market '{}', date '{}' SKIPPED: No valid prices could be aggregated for its specific varieties.", recordsProcessedCounter, csvRecord.getRecordNumber(), cropNameCsv, market.getName(), marketDataDate);
                        skippedProdRecordsDueToNoPrice++;
                        // Do NOT 'continue' here if you want to process the next CSV row even if this one is skipped.
                        // The flow will naturally proceed to the next CSVRecord.
                    }

                    if (productionMarketDataBatch.size() >= 200) { // Batch save PRODUCTION records
                        marketDataRepository.saveAll(productionMarketDataBatch);
                        log.debug("Saved batch of {} PRODUCTION MarketData records from CSV.", productionMarketDataBatch.size());
                        productionMarketDataBatch.clear();
                    }
                } catch (Exception e) {
                    failedRecordsCounter++;
                    log.error("Error processing CSV record #{} (CSV row {}): {}. Record Data: {}", recordsProcessedCounter, csvRecord.getRecordNumber(), e.getMessage(), csvRecord.toMap(), e);
                }
            }

            if (!productionMarketDataBatch.isEmpty()) {
                marketDataRepository.saveAll(productionMarketDataBatch);
                log.info("Saved final batch of {} PRODUCTION MarketData records from CSV.", productionMarketDataBatch.size());
            }
            log.info("Finished loading crop yield data from CSV. Total records attempted: {}. Successfully saved PRODUCTION records: {}. Skipped (no price): {}. Failed recs: {}.", recordsProcessedCounter, successfullySavedProdRecords, skippedProdRecordsDueToNoPrice, failedRecordsCounter);
            if (MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING > 0 && recordsProcessedCounter >= MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING) {
                log.info("CSV processing was limited to {} records for testing.", MAX_CSV_RECORDS_TO_PROCESS_FOR_TESTING);
            }

        } catch (IOException e) {
            log.error("IOException during CSV processing (file: {}): {}", CROP_YIELD_CSV_PATH, e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error during CSV processing (file: {}): {}", CROP_YIELD_CSV_PATH, e.getMessage(), e);
        }
    }

    private void loadSpecificVarietiesFromJsonMapping() {
        log.info("Loading specific crop varieties from JSON mapping: {}", CROP_VARIETY_MAPPING_JSON_PATH);
        Resource resource = new ClassPathResource(CROP_VARIETY_MAPPING_JSON_PATH);
        if (!resource.exists()) {
            log.error("CRITICAL: JSON mapping file MISSING: {}", CROP_VARIETY_MAPPING_JSON_PATH);
            return;
        }
        try (InputStream is = resource.getInputStream()) {
            Map<String, List<String>> cropToVarietiesMap = objectMapper.readValue(is, new TypeReference<>() {
            });
            int specificVarietiesCreated = 0;
            int mappingsProcessed = 0;
            for (Map.Entry<String, List<String>> entry : cropToVarietiesMap.entrySet()) {
                mappingsProcessed++;
                String csvCropNameKey = entry.getKey();
                Crop parentCrop = getOrCreateCrop(csvCropNameKey); // Uses main name from CSV key
                if (parentCrop == null) {
                    log.warn("Cannot find/create parent Crop for key '{}' from JSON. Skipping its varieties.", csvCropNameKey);
                    continue;
                }

                for (String varietyNameFromJson : entry.getValue()) {
                    // Normalize varietyNameFromJson (preserve parentheses, uppercase) for checking against validCommoditiesForPriceModel
                    String normalizedVarietyForCheck = normalizeReferenceValue(varietyNameFromJson, false, true);

                    if (validCommoditiesForPriceModel != null && validCommoditiesForPriceModel.contains(normalizedVarietyForCheck)) {
                        // Create CropVariety entity using the name as it appears in JSON (original case after trim)
                        CropVariety specificVariety = getOrCreateSpecificCropVariety(parentCrop, varietyNameFromJson.trim());
                        if (specificVariety != null) specificVarietiesCreated++;
                    } else {
                        log.warn("Variety '{}' (normalized check: '{}') from JSON for CSV crop key '{}' is NOT a valid price model commodity. Skipping specific variety creation.", varietyNameFromJson, normalizedVarietyForCheck, csvCropNameKey);
                    }
                }
            }
            log.info("JSON variety mapping: Processed {} CSV crop mappings, created/found {} specific varieties linked to valid commodities.", mappingsProcessed, specificVarietiesCreated);
        } catch (IOException e) {
            log.error("Error reading/parsing JSON mapping file {}: {}", CROP_VARIETY_MAPPING_JSON_PATH, e.getMessage(), e);
        }
    }


    private void loadForecastedPriceMarketData() {
        log.info("Loading forecasted price data into MarketData...");
        List<CropVariety> allVarieties = cropVarietyRepository.findAll();
        if (allVarieties.isEmpty()) {
            log.warn("No crop varieties for price forecast.");
            return;
        }
        List<Market> mkts = marketRepository.findAll().stream().filter(m -> StringUtils.hasText(m.getRegion()) && validStatesForYieldModel.contains(normalizeReferenceValue(m.getRegion(), true, true))).collect(Collectors.toList());
        if (mkts.isEmpty()) {
            log.warn("No valid markets for price forecast.");
            return;
        }

        Collections.shuffle(allVarieties);
        List<CropVariety> varsToForecast = allVarieties.stream().limit(MAX_PRICE_FORECAST_VARIETY_COMBINATIONS).collect(Collectors.toList());
        log.info("Price forecast for {} distinct varieties, across available markets.", varsToForecast.size());
        List<MarketData> batch = new ArrayList<>(200);
        LocalDate tdy = LocalDate.now();
        int ok = 0;
        Unit priceU = getOrCreateUnit("INR", "₹");

        for (CropVariety v : varsToForecast) {
            if (v.getCrop() == null) {
                log.warn("Skip price forecast for var '{}' (ID:{}), null parent crop.", v.getName(), v.getId());
                continue;
            }

            // Use the variety's own name for mapping to a commodity.
            // mapVarietyToModelCommodity now expects a name that could be directly from the commodity list (from JSON)
            // or a generic name (which will likely not map and is fine).
            Optional<String> cmdOpt = mapVarietyToModelCommodity(v.getName());

            if (!cmdOpt.isPresent()) {
                // If it's a generic variety (e.g., "Arhar/Tur (General)"), its name won't map directly.
                // For generic varieties, we might still want to try getting a price for the base CSV crop name if it's a valid commodity.
                // However, your JSON mapping should ideally provide the specific varieties to use.
                // If many specific varieties are created for this crop, this generic one might not need a price.
                // For now, only direct mapping of variety name is prioritized.
                log.trace("Price forecast skip: Variety '{}' did not map directly to a price commodity.", v.getName());
                continue;
            }
            String cmd = cmdOpt.get();
            log.debug("Attempting price forecast for commodity: '{}' (from variety: '{}')", cmd, v.getName());
            List<Market> selMkts = new ArrayList<>(mkts);
            Collections.shuffle(selMkts);
            selMkts = selMkts.stream().limit(MAX_PRICE_FORECAST_MARKET_COMBINATIONS_PER_VARIETY).collect(Collectors.toList());
            for (Market m : selMkts) {
                String st = normalizeReferenceValue(m.getRegion(), true, true); // Main name, uppercase state for API
                for (int i = 0; i < PRICE_FORECAST_DAYS_AHEAD; i++) {
                    LocalDate tD = tdy.plusDays(i);
                    PricePredictionRequestDto rq = new PricePredictionRequestDto(cmd, tD.toString(), st);
                    try {
                        Optional<PricePredictionResponseDto> rp = externalForecastClient.predictPrice(rq);
                        if (rp.isPresent() && rp.get().getPredictedPrice() != null) {
                            MarketData md = new MarketData();
                            md.setCropVariety(v);
                            md.setMarket(m);
                            md.setDate(tD);
                            md.setDataType(MarketDataType.PRICE);
                            md.setPrice(rp.get().getPredictedPrice());
                            md.setSource(FORECASTED_PRICE_SOURCE_TAG);
                            md.setUnit(priceU);
                            batch.add(md);
                            ok++;
                            if (batch.size() >= 100) {
                                marketDataRepository.saveAll(batch);
                                log.debug("Price forecast batch: {}", batch.size());
                                batch.clear();
                            }
                        }
                    } catch (Exception e) {
                        log.error("API Price forecast fail: C={},D={},S={}. E:{}", cmd, tD, st, e.getMessage().split("\n")[0]);
                    }
                }
            }
        }
        if (!batch.isEmpty()) {
            marketDataRepository.saveAll(batch);
            log.info("Price forecast final batch: {}", batch.size());
        }
        log.info("Price forecast load done. OK: {} price points for {} varieties.", ok, varsToForecast.size());
    }

    private void loadYieldRecommendationsFromApi() {
        log.info("Loading yield recommendations from API...");
        List<Market> csvMkts = new ArrayList<>(marketCache.values());
        Collections.shuffle(csvMkts);
        List<Market> mktsForRec = csvMkts.stream().filter(m -> StringUtils.hasText(m.getRegion()) && StringUtils.hasText(m.getLocation()) && validStatesForYieldModel.contains(normalizeReferenceValue(m.getRegion(), false, true))).limit(MAX_YIELD_RECOMMENDATION_LOCATIONS).collect(Collectors.toList());
        if (mktsForRec.isEmpty()) {
            log.warn("No CSV mkts for yield recs.");
            return;
        }
        int targetYr = LocalDate.now().getYear() + YIELD_RECOMMENDATION_YEAR_OFFSET;
        LocalDate fetchDt = LocalDate.now();
        List<YieldRecommendation> recsToSave = new ArrayList<>();
        int procLoc = 0, totalSaved = 0;
        for (Market m : mktsForRec) {
            String stAPI = normalizeReferenceValue(m.getRegion(), false, true); // preserve parentheses=false, toUpper=true for API
            String diAPI = normalizeReferenceValue(m.getLocation(), false, true);
            YieldRecommendationRequestDto req = new YieldRecommendationRequestDto();
            req.setState(stAPI);
            req.setDistrict(diAPI);
            req.setCropYear(targetYr);
            log.info("Fetching yield recs for St:{},Di:{},Yr:{}", stAPI, diAPI, targetYr);
            try {
                Optional<Map<String, List<CropRecommendationDto>>> resOpt = externalForecastClient.getYieldRecommendations(req);
                if (resOpt.isPresent()) {
                    Map<String, List<CropRecommendationDto>> recMap = resOpt.get();
                    for (Map.Entry<String, List<CropRecommendationDto>> e : recMap.entrySet()) {
                        Season sEnum = parseSeason(e.getKey());
                        if (sEnum == Season.UNKNOWN) {
                            log.warn("Unk season '{}' in yield rec for {},{}.", e.getKey(), stAPI, diAPI);
                            continue;
                        }
                        for (CropRecommendationDto dto : e.getValue()) {
                            YieldRecommendation yr = new YieldRecommendation(m.getRegion(), m.getLocation(), targetYr, sEnum, normalizeReferenceValue(dto.getCrop(), false, true), normalizeReferenceValue(dto.getDistrict(), false, true), BigDecimal.valueOf(dto.getPredictedYield()), fetchDt);
                            recsToSave.add(yr);
                        }
                    }
                } // Store normalized (original case) crop/district
                else {
                    log.warn("No yield recs from API for St:{},Di:{},Yr:{}", stAPI, diAPI, targetYr);
                }
            } catch (Exception e) {
                log.error("API yield rec fail:St={},Di={},Yr={}. Err:{}", stAPI, diAPI, targetYr, e.getMessage().split("\n")[0]);
            }
            procLoc++;
            if (recsToSave.size() >= 100) {
                yieldRecommendationRepository.saveAll(recsToSave);
                totalSaved += recsToSave.size();
                log.debug("Yield rec batch:{}. Total:{}", recsToSave.size(), totalSaved);
                recsToSave.clear();
            }
        }
        if (!recsToSave.isEmpty()) {
            yieldRecommendationRepository.saveAll(recsToSave);
            totalSaved += recsToSave.size();
            log.info("Yield rec final batch:{}.", recsToSave.size());
        }
        log.info("Yield rec load: Queried {} locs. Saved {} total recs.", procLoc, totalSaved);
    }


    private Map<Long, User> loadMinimalUsers(Map<ERole, Role> rls) {
        if (userRepository.count() >= NUM_MINIMAL_USERS) {
            log.info("Users exist ({}). Skip minimal creation.", userRepository.count());
            return userRepository.findAll().stream().collect(Collectors.toMap(User::getId, u -> u));
        }
        log.info("User count low. Creating {} minimal users.", NUM_MINIMAL_USERS);
        List<User> toSave = new ArrayList<>();
        List<String> uRegs = new ArrayList<>(regionsFromCsv);
        if (uRegs.isEmpty()) uRegs.add("DefaultState");
        Random rnd = new Random();
        String dr = uRegs.get(rnd.nextInt(uRegs.size()));
        if (userRepository.findByEmail("admin@agritrade.com").isEmpty())
            toSave.add(createUser("admin@agritrade.com", "Admin", "Main", dr, rls, ERole.ROLE_ADMIN, ERole.ROLE_USER));
        if (userRepository.findByEmail("farmer1@agritrade.com").isEmpty())
            toSave.add(createUser("farmer1@agritrade.com", "Farmer", "One", uRegs.get(rnd.nextInt(uRegs.size())), rls, ERole.ROLE_FARMER));
        if (userRepository.findByEmail("officer1@agritrade.com").isEmpty())
            toSave.add(createUser("officer1@agritrade.com", "Officer", "Area", uRegs.get(rnd.nextInt(uRegs.size())), rls, ERole.ROLE_REGIONAL_OFFICER));
        if (userRepository.findByEmail("trader1@agritrade.com").isEmpty())
            toSave.add(createUser("trader1@agritrade.com", "Trader", "First", uRegs.get(rnd.nextInt(uRegs.size())), rls, ERole.ROLE_TRADER));
        if (!toSave.isEmpty()) userRepository.saveAll(toSave);
        log.info("Loaded {} new minimal users.", toSave.size());
        return userRepository.findAll().stream().collect(Collectors.toMap(User::getId, u -> u));
    }

    private User createUser(String e, String f, String l, String r, Map<ERole, Role> rs, ERole... rls) {
        User u = new User(e, passwordEncoder.encode("Pass@word1"), f, l);
        u.setRegion(r);
        u.setRoles(Arrays.stream(rls).map(rs::get).filter(Objects::nonNull).collect(Collectors.toSet()));
        return u;
    }

    private void loadNonCropRelatedMockData(Map<Long, User> us, Map<Long, CropVariety> vs, Map<Long, Market> ms) {
        log.info("Loading other non-crop mock data...");
        if (settingRepository.count() == 0) {
            settingRepository.saveAll(List.of(new Setting("site_name", "AgriTrade Insights", "Public name"), new Setting("records_per_page", "20", "Default items")));
            log.info("Loaded settings.");
        }
        if (contentInsightRepository.count() == 0 && !us.isEmpty()) {
            log.info("Loading mock ContentInsights...");
            List<ContentInsight> cis = new ArrayList<>();
            User au = us.values().iterator().next();
            Random r = ThreadLocalRandom.current();
            List<String> crs = new ArrayList<>(regionsFromCsv);
            if (crs.isEmpty()) crs.add("General");
            for (int i = 0; i < NUM_CONTENT_INSIGHTS; i++) {
                ContentInsight ci = new ContentInsight();
                ci.setAuthor(au);
                ci.setTitle("Insight " + crs.get(r.nextInt(crs.size())) + " #" + (i + 1));
                ci.setSlug("insight-slg-" + (i + 1) + System.nanoTime());
                ci.setBody("Mock content body...");
                ci.setType(r.nextBoolean() ? ContentType.NEWS : ContentType.INSIGHT);
                ci.setStatus(ContentStatus.PUBLISHED);
                ci.setPublishedDate(Instant.now().minus(r.nextInt(15) + 1, ChronoUnit.DAYS));
                ci.setRegion(crs.get(r.nextInt(crs.size())));
                cis.add(ci);
            }
            contentInsightRepository.saveAll(cis);
            log.info("Loaded {} ContentInsights.", cis.size());
        }
        if (alertConfigurationRepository.count() == 0 && !us.isEmpty() && !vs.isEmpty()) {
            log.info("Loading mock AlertConfigs...");
            List<AlertConfiguration> acs = new ArrayList<>();
            Random r = ThreadLocalRandom.current();
            List<User> uL = new ArrayList<>(us.values());
            List<CropVariety> vL = new ArrayList<>(vs.values());
            List<Market> mL = new ArrayList<>(ms.values());
            for (User u : uL)
                for (int i = 0; i < NUM_ALERTS_PER_USER; ++i) {
                    if (vL.isEmpty()) break;
                    AlertConfiguration ac = new AlertConfiguration();
                    ac.setUser(u);
                    CropVariety v = vL.get(r.nextInt(vL.size()));
                    ac.setCropVariety(v);
                    if (!mL.isEmpty() && r.nextBoolean()) ac.setMarket(mL.get(r.nextInt(mL.size())));
                    ac.setPriceThreshold(BigDecimal.valueOf(100 + r.nextInt(200)).setScale(2, RoundingMode.HALF_UP));
                    ac.setCondition(r.nextBoolean() ? AlertCondition.ABOVE : AlertCondition.BELOW);
                    ac.setActive(r.nextBoolean());
                    acs.add(ac);
                }
            alertConfigurationRepository.saveAll(acs);
            log.info("Loaded {} AlertConfigs.", acs.size());
        }
        if (userRequestRepository.count() == 0 && !us.isEmpty()) {
            log.info("Loading mock UserRequests...");
            List<UserRequest> urs = new ArrayList<>();
            Random r = ThreadLocalRandom.current();
            for (User u : us.values())
                for (int i = 0; i < NUM_USER_REQUESTS_PER_USER; ++i) {
                    UserRequest ur = new UserRequest();
                    ur.setUser(u);
                    ur.setRequestType(RequestType.values()[r.nextInt(RequestType.values().length)]);
                    ur.setDetails("Mock req details");
                    ur.setStatus(RequestStatus.values()[r.nextInt(RequestStatus.values().length)]);
                    ur.setPriority(RequestPriority.values()[r.nextInt(RequestPriority.values().length)]);
                    urs.add(ur);
                }
            userRequestRepository.saveAll(urs);
            log.info("Loaded {} UserRequests.", urs.size());
        }
        if (operationalAlertRepository.count() == 0 && !us.isEmpty()) {
            log.info("Loading mock OpAlerts...");
            List<OperationalAlert> oas = new ArrayList<>();
            Random r = ThreadLocalRandom.current();
            User isu = us.values().iterator().next();
            List<String> crs = new ArrayList<>(regionsFromCsv);
            if (crs.isEmpty()) crs.add("National");
            for (int i = 0; i < NUM_OPERATIONAL_ALERTS; ++i) {
                OperationalAlert oa = new OperationalAlert();
                oa.setIssuedBy(isu);
                oa.setTitle("OpAlert " + (i + 1) + ": " + crs.get(r.nextInt(crs.size())));
                oa.setDescription("Mock op alert.");
                oa.setSeverity(AlertSeverity.values()[r.nextInt(AlertSeverity.values().length)]);
                oa.setStatus(AlertStatus.ACTIVE);
                oa.setTargetRegion(crs.get(r.nextInt(crs.size())));
                oa.setExpiresAt(Instant.now().plus(r.nextInt(7) + 1, ChronoUnit.DAYS));
                oas.add(oa);
            }
            operationalAlertRepository.saveAll(oas);
            log.info("Loaded {} OpAlerts.", oas.size());
        }
    }

    private void loadForecastsTableDataViaApi(Map<Long, CropVariety> vs, Map<Long, Market> ms) {
        if (forecastRepository.count() >= FORECAST_TABLE_COUNT_THRESHOLD) {
            log.info("'forecasts' table count ({}) OK.", forecastRepository.count());
            return;
        }
        log.info("Loading 'forecasts' table API: max {} combos, {} days...", MAX_FORECAST_TABLE_API_COMBINATIONS, FORECAST_TABLE_DAYS_AHEAD);
        List<Forecast> fcs = new ArrayList<>();
        LocalDate tdy = LocalDate.now();
        List<Map.Entry<CropVariety, Market>> cmbs = new ArrayList<>();
        List<Map.Entry<CropVariety, Market>> finalCmbs = cmbs;
        vs.values().forEach(v -> {
            if (v.getCrop() != null) ms.values().forEach(m -> finalCmbs.add(Map.entry(v, m)));
        });
        Collections.shuffle(cmbs);
        cmbs = cmbs.stream().limit(MAX_FORECAST_TABLE_API_COMBINATIONS).collect(Collectors.toList());
        for (Map.Entry<CropVariety, Market> e : cmbs) {
            CropVariety v = e.getKey();
            Market m = e.getValue();
            Optional<String> cOpt = mapVarietyToModelCommodity(v.getCrop().getName()).or(() -> mapVarietyToModelCommodity(v.getName())); // Try crop then variety
            String sRaw = m.getRegion();
            String sNorm = normalizeReferenceValue(sRaw, false, true);
            if (cOpt.isEmpty() || !StringUtils.hasText(sNorm) || !validStatesForYieldModel.contains(sNorm)) continue;
            String c = cOpt.get();
            for (int day = 0; day < FORECAST_TABLE_DAYS_AHEAD; day++) {
                LocalDate td = tdy.plusDays(day);
                PricePredictionRequestDto rq = new PricePredictionRequestDto(c, td.toString(), sNorm);
                try {
                    Optional<PricePredictionResponseDto> rp = externalForecastClient.predictPrice(rq);
                    if (rp.isPresent() && rp.get().getPredictedPrice() != null) {
                        Forecast f = new Forecast();
                        f.setCropVariety(v);
                        f.setForecastDate(tdy);
                        f.setTargetDate(td);
                        f.setPredictedPrice(rp.get().getPredictedPrice());
                        f.setModelUsed("Ext.API(ForecastTbl)");
                        fcs.add(f);
                    }
                } catch (Exception ex) {
                    log.error("API err(FC Tbl):C={},D={},S={}. E:{}", c, td, sNorm, ex.getMessage().split("\n")[0]);
                }
            }
        }
        if (!fcs.isEmpty()) {
            forecastRepository.saveAll(fcs);
            log.info("Saved {} recs to 'forecasts' table.", fcs.size());
        } else {
            log.info("No recs for 'forecasts' table via API.");
        }
    }

    private void validateCsvRowAgainstModelReferences(CSVRecord r, String st, String di, String cr, String se) {
        String normStUp = normalizeReferenceValue(st, true, true);
        String normDiUp = normalizeReferenceValue(di, true, true);
        String normCrUpYield = normalizeReferenceValue(cr, true, true);

        if (validStatesForYieldModel != null && !validStatesForYieldModel.contains(normStUp))
            log.warn("Model Compat: CSV St '{}' (CSV:'{}') @row {} not in yield states.", normStUp, st, r.getRecordNumber());
        if (validDistrictsForYieldModel != null && !validDistrictsForYieldModel.contains(normDiUp))
            log.warn("Model Compat: CSV Di '{}'(St:'{}', CSV:'{}') @row {} not in yield dists.", normDiUp, normStUp, di, r.getRecordNumber());
        if (validCropsForYieldModel != null && !validCropsForYieldModel.contains(normCrUpYield))
            log.warn("Model Compat: CSV Cr main name '{}' (from CSV:'{}') @row {} not in yield crops.", normCrUpYield, cr, r.getRecordNumber());

        Optional<String> preliminaryPriceMapCheck = mapVarietyToModelCommodity(cr);
        if (!preliminaryPriceMapCheck.isPresent()) {
            log.warn("Model Compat: CSV Cr '{}' (CSV:'{}') @row {} does not directly map to a price commodity. Specific varieties from JSON will be used for price forecasting.", cr, cr, r.getRecordNumber());
        }

        Season ps = parseSeason(se);
        String psUpper = ps.name().toUpperCase(); // e.g., "WHOLE_YEAR"

        if (validSeasonsForYieldModel != null && ps != Season.UNKNOWN && !validSeasonsForYieldModel.contains(psUpper)) {
            log.warn("Model Compat: CSV Se '{}'(P:{}) @row {} not in yield seasons (Content: [{}], Size: {}). CSV:'{}'", se, psUpper, r.getRecordNumber(), String.join(",", validSeasonsForYieldModel), validSeasonsForYieldModel.size(), se);
        }
    }


    private Optional<String> mapVarietyToModelCommodity(String nameToMap) {
        if (nameToMap == null || nameToMap.isBlank() || validCommoditiesForPriceModel == null) {
            return Optional.empty();
        }
        // Normalize preserving parentheses, and convert to uppercase for matching
        String normalizedNameToMapUpper = normalizeReferenceValue(nameToMap, false, true);
        log.trace("mapVarietyToModelCommodity - Input: '{}', Normalized for check: '{}'", nameToMap, normalizedNameToMapUpper);

        if (validCommoditiesForPriceModel.contains(normalizedNameToMapUpper)) {
            log.debug("Mapped name '{}' directly to price commodity '{}'", nameToMap, normalizedNameToMapUpper);
            return Optional.of(normalizedNameToMapUpper);
        }

        log.trace("Failed to map '{}' (normalized: '{}') to any known price commodity.", nameToMap, normalizedNameToMapUpper);
        return Optional.empty();
    }

    private Integer parseInteger(String v) {
        if (!StringUtils.hasText(v) || "NA".equalsIgnoreCase(v.trim()) || "-".equals(v.trim())) return null;
        try {
            return Integer.parseInt(v.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private BigDecimal parseBigDecimal(String v) {
        if (!StringUtils.hasText(v) || "NA".equalsIgnoreCase(v.trim()) || "-".equals(v.trim())) return null;
        try {
            return new BigDecimal(v.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Season parseSeason(String s) {
        if (!StringUtils.hasText(s)) return Season.UNKNOWN;
        String us = StringUtils.trimWhitespace(s).toUpperCase();
        if (us.contains("KHARIF") || us.equals("MONSOON")) return Season.MONSOON;
        if (us.contains("RABI") || us.equals("WINTER")) return Season.WINTER;
        if (us.contains("ZAID") || us.equals("SUMMER")) return Season.SUMMER;
        if (us.equals("AUTUMN")) return Season.AUTUMN;
        if (us.equals("WHOLE YEAR") || us.contains("ANNUAL")) return Season.WHOLE_YEAR;
        try {
            return Season.valueOf(us);
        } catch (IllegalArgumentException e) {
            return Season.UNKNOWN;
        }
    }

    private LocalDate deriveDateFromSeason(Integer y, Season s) {
        if (y == null || s == null || s == Season.UNKNOWN) return null;
        try {
            switch (s) {
                case MONSOON:
                    return LocalDate.of(y, Month.SEPTEMBER, 30);
                case WINTER:
                    return LocalDate.of(y, Month.DECEMBER, 31);
                case SUMMER:
                    return LocalDate.of(y, Month.JUNE, 30);
                case AUTUMN:
                    return LocalDate.of(y, Month.NOVEMBER, 30);
                case WHOLE_YEAR:
                    return LocalDate.of(y, Month.DECEMBER, 31);
                default:
                    return null;
            }
        } catch (java.time.DateTimeException e) {
            log.error("Date derive err: Y={},S={}: {}", y, s, e.getMessage());
            return null;
        }
    }

    private Set<String> loadSetFromClasspathResource(String path, boolean removeParentheses, boolean toUpperCase) {
        Resource resource = new ClassPathResource(path);
        Set<String> resultSet = new HashSet<>();
        if (!resource.exists()) {
            log.error("Ref file MISSING: {}", path);
            return resultSet;
        }
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            String content = FileCopyUtils.copyToString(reader);
            resultSet = Stream.of(content.split("\\r?\\n")).map(String::trim).filter(s -> !s.isEmpty()).map(s -> normalizeReferenceValue(s, removeParentheses, toUpperCase)).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
        } catch (IOException e) {
            log.error("Ref file READ err {}: {}", path, e.getMessage());
        }
        return resultSet;
    }

    private String normalizeReferenceValue(String value, boolean removeParenthesesContent, boolean toUpperCase) {
        if (value == null) return "";
        String cleaned = value.replaceAll("^['\"\\[\\]]+|['\"\\[\\]]+$", "").trim();
        if (removeParenthesesContent) {
            cleaned = cleaned.replaceAll("\\s*\\(.*?\\)\\s*", " ").trim();
            cleaned = cleaned.replaceAll("\\s+", " ").trim();
        } else {
            cleaned = cleaned.replaceAll("\\s+", " ").trim();
        }
        return toUpperCase ? cleaned.toUpperCase() : cleaned;
    }

    private void parseYieldListFile(String path) {
        Resource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            log.error("Yield list file MISSING: {}. Crop/Season validation incomplete.", path);
            validCropsForYieldModel = new HashSet<>();
            validSeasonsForYieldModel = new HashSet<>();
            return;
        }
        validCropsForYieldModel = new HashSet<>();
        validSeasonsForYieldModel = new HashSet<>();
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            String content = FileCopyUtils.copyToString(reader);
            Arrays.stream(content.split("Classes for ")).map(String::trim).filter(s -> !s.isEmpty()).forEach(section -> {
                if (section.toLowerCase().startsWith("crop:"))
                    extractListValues(section.substring("crop:".length()), validCropsForYieldModel, true, true); // remove parentheses for crops
                else if (section.toLowerCase().startsWith("season:"))
                    extractListValues(section.substring("season:".length()), validSeasonsForYieldModel, true, true); // remove parentheses for seasons initially
            });
        } catch (IOException e) {
            log.error("Yield list file PARSE err {}: {}", path, e.getMessage());
        }
    }

    private void extractListValues(String listString, Set<String> targetSet, boolean removeParentheses, boolean toUpperCase) {
        listString = listString.trim();
        if (listString.startsWith("[") && listString.endsWith("]")) {
            listString = listString.substring(1, listString.length() - 1);
            Stream.of(listString.split(",")).map(s -> s.replaceAll("^['\"]|['\"]$", "").trim()) // Remove only surrounding quotes for individual items
                    .filter(s -> !s.isEmpty()).forEach(s -> {
                        String normalizedValue = normalizeReferenceValue(s, removeParentheses, toUpperCase);
                        // Specifically for seasons, convert space to underscore to match enum.name()
                        if (targetSet == validSeasonsForYieldModel && normalizedValue.contains(" ")) {
                            normalizedValue = normalizedValue.replace(" ", "_");
                        }
                        targetSet.add(normalizedValue);
                    });
        } else {
            log.warn("List parse err from: {}", listString.substring(0, Math.min(listString.length(), 50)));
        }
    }

    private void loadForecastedPriceMarketDataForFutureOrUncovered() {
        log.info("Loading forecasted price data into MarketData table for FUTURE DATES or UNCOVERED VARIETIES...");
        List<CropVariety> allSpecificVarieties = cropVarietyRepository.findAll().stream().filter(v -> !v.getName().endsWith(" (General)")) // Only specific varieties from JSON mapping
                .collect(Collectors.toList());

        if (allSpecificVarieties.isEmpty()) {
            log.warn("No specific crop varieties found to fetch future/uncovered prices for.");
            return;
        }
        List<Market> mkts = marketRepository.findAll().stream().filter(m -> StringUtils.hasText(m.getRegion()) && validStatesForYieldModel.contains(normalizeReferenceValue(m.getRegion(), true, true))).collect(Collectors.toList());
        if (mkts.isEmpty()) {
            log.warn("No valid markets for future price forecast.");
            return;
        }

        Collections.shuffle(allSpecificVarieties);
        List<CropVariety> varsToForecast = allSpecificVarieties.stream().limit(MAX_PRICE_FORECAST_VARIETY_COMBINATIONS).collect(Collectors.toList());
        log.info("Future Price forecast for up to {} specific varieties.", varsToForecast.size());
        List<MarketData> batch = new ArrayList<>(200);
        LocalDate today = LocalDate.now();
        int pricesCreated = 0;
        Unit priceU = getOrCreateUnit("INR", "₹");

        for (CropVariety v : varsToForecast) {
            Optional<String> cmdOpt = mapVarietyToModelCommodity(v.getName()); // mapVarietyToModelCommodity expects direct model commodity name
            if (!cmdOpt.isPresent()) {
                log.trace("Future price skip: Specific variety '{}' !map to price commodity.", v.getName());
                continue;
            }
            String cmd = cmdOpt.get();

            if (problematicCommoditiesDuringRun.contains(cmd)) { // Check if already flagged
                log.warn("Skipping future price API call for already known problematic commodity: '{}' (from variety '{}')", cmd, v.getName());
                continue;
            }
            log.debug("Attempting future price forecast for commodity: '{}' (from specific variety: '{}')", cmd, v.getName());
            List<Market> selMkts = new ArrayList<>(mkts);
            Collections.shuffle(selMkts);
            selMkts = selMkts.stream().limit(MAX_PRICE_FORECAST_MARKET_COMBINATIONS_PER_VARIETY).collect(Collectors.toList());

            for (Market m : selMkts) {
                String st = normalizeReferenceValue(m.getRegion(), true, true);
                for (int i = 1; i <= PRICE_FORECAST_DAYS_AHEAD; i++) { // Start from tomorrow
                    LocalDate targetDate = today.plusDays(i);
                    if (marketDataRepository.existsByCropVarietyAndMarketAndDateAndSource(v, m, targetDate, FORECASTED_PRICE_SOURCE_TAG)) {
                        log.trace("Future price already exists for Var:{}, Mkt:{}, Date:{}, Src:{}. Skipping.", v.getId(), m.getId(), targetDate, FORECASTED_PRICE_SOURCE_TAG);
                        continue;
                    }
                    PricePredictionRequestDto rq = new PricePredictionRequestDto(cmd, targetDate.toString(), st);
                    try {
                        Optional<PricePredictionResponseDto> rp = externalForecastClient.predictPrice(rq);
                        if (rp.isPresent() && rp.get().getPredictedPrice() != null) {
                            MarketData md = new MarketData();
                            md.setCropVariety(v);
                            md.setMarket(m);
                            md.setDate(targetDate);
                            md.setDataType(MarketDataType.PRICE);
                            md.setPrice(rp.get().getPredictedPrice());
                            md.setSource(FORECASTED_PRICE_SOURCE_TAG);
                            md.setUnit(priceU);
                            md.setCropYear(targetDate.getYear());
                            if (v.getCrop() != null) md.setSeason(v.getCrop().getSeasonFromDate(targetDate));
                            else md.setSeason(Season.UNKNOWN);
                            batch.add(md);
                            pricesCreated++;
                            if (batch.size() >= 100) {
                                marketDataRepository.saveAll(batch);
                                log.debug("Future price batch: {}", batch.size());
                                batch.clear();
                            }
                        }
                    } catch (WebClientResponseException webEx) {
                        String errBody = webEx.getResponseBodyAsString();
                        if (errBody != null && errBody.contains("not found in available commodities")) {
                            log.error("PYTHON API ERROR (Future Prices) for commodity '{}': Not found by Python model. Adding to problematic list.", cmd);
                            problematicCommoditiesDuringRun.add(cmd); // Flag this commodity
                            break; // Stop trying this commodity for other dates/markets in this specific loop
                        } else {
                            log.error("API Future Price forecast fail: C={},D={},S={}. Status:{}, Body:{}. E:{}", cmd, targetDate, st, webEx.getStatusCode(), errBody, webEx.getMessage().split("\n")[0]);
                        }
                    } catch (Exception e) {
                        log.error("Generic API Future Price forecast fail: C={},D={},S={}. E:{}", cmd, targetDate, st, e.getMessage().split("\n")[0]);
                    }
                    if (problematicCommoditiesDuringRun.contains(cmd))
                        break; // If commodity became problematic, stop for this market
                }
                if (problematicCommoditiesDuringRun.contains(cmd))
                    break; // If commodity became problematic, stop for this variety
            }
        }
        if (!batch.isEmpty()) {
            marketDataRepository.saveAll(batch);
            log.info("Future price final batch: {}", batch.size());
        }
        log.info("Future price forecast load done. OK: {} new price points created.", pricesCreated);
    }
}
