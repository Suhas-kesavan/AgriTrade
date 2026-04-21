package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.client.ExternalForecastClient;
import com.agritradeinsights.backend.dto.CropRecommendationDto;
import com.agritradeinsights.backend.dto.YieldRecommendationRequestDto;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.FileCopyUtils;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher; // Import Matcher
import java.util.regex.Pattern; // Import Pattern
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class RecommendationServiceImpl implements RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationServiceImpl.class);

    @Autowired
    private ExternalForecastClient externalClient;

    // --- Reference Data ---
    private Set<String> validStates = new HashSet<>();
    private Set<String> validDistricts = new HashSet<>();
    // Optional: Load valid crops/seasons if needed for further validation

    @PostConstruct
    public void loadReferenceData() {
        // Load states (same as in ForecastService)
        validStates = loadSetFromClasspathResource("reference/yield_list_states.txt");
        // Load districts
        validDistricts = loadDistrictSetFromClasspathResource("reference/yield_list_districts.txt"); // Assumes districts extracted
        log.info("Loaded {} valid state names for recommendations.", validStates.size());
        log.info("Loaded {} valid district names for recommendations.", validDistricts.size());
    }

    // Reusable helper from ForecastService (or move to a utility class)
    private Set<String> loadSetFromClasspathResource(String path) {
        Resource resource = new ClassPathResource(path);
        Set<String> resultSet = new HashSet<>();
        if (!resource.exists()) {
            log.error("Reference data file not found at classpath: {}", path);
            return resultSet;
        }
        try (Reader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            String content = FileCopyUtils.copyToString(reader);
            resultSet = Stream.of(content.split("\\r?\\n"))
                              .map(String::trim)
                              .map(s -> s.replaceAll("^['\"]|['\"]$", ""))
                              .map(s -> s.replaceAll("^\\W+|\\W+$", ""))
                              .filter(s -> !s.isEmpty())
                              .collect(Collectors.toSet());
        } catch (IOException e) {
            log.error("Failed to read reference data from classpath: {}", path, e);
        }
        return resultSet;
    }
     // Specific helper to load districts (might need adjustment based on file format)
     private Set<String> loadDistrictSetFromClasspathResource(String path) {
        // Use the same logic as loadSetFromClasspathResource if it's one district per line
        return loadSetFromClasspathResource(path);
        // If the format is different (e.g., within the original yield_list.txt),
        // adjust the reading/parsing logic here.
     }


    @Override
    public Map<String, List<CropRecommendationDto>> getYieldRecommendations(YieldRecommendationRequestDto requestDto) {
        log.info("Processing yield recommendation request: State={}, District={}, Year={}",
                 requestDto.getState(), requestDto.getDistrict(), requestDto.getCropYear());

        // 1. Validate Inputs against loaded reference data
        String state = validateReferenceData("State", requestDto.getState(), validStates);
        String district = validateReferenceData("District", requestDto.getDistrict(), validDistricts);

        // Prepare validated request for client
        YieldRecommendationRequestDto validatedRequest = new YieldRecommendationRequestDto();
        validatedRequest.setState(state);
        validatedRequest.setDistrict(district);
        validatedRequest.setCropYear(requestDto.getCropYear());

        // 2. Call External Client
        Optional<Map<String, List<CropRecommendationDto>>> responseOpt =
            externalClient.getYieldRecommendations(validatedRequest);

        // 3. Return result or empty map/throw exception on failure
        if (responseOpt.isPresent()) {
            return responseOpt.get();
        } else {
            log.error("Failed to get yield recommendations from external service for request: {}", requestDto);
            // Return empty map or throw a custom service-level exception
            return Collections.emptyMap();
            // throw new ExternalServiceException("Failed to retrieve yield recommendations.");
        }
    }

    // Helper for validation
    private String validateReferenceData(String fieldName, String value, Set<String> validSet) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank.");
        }
        String trimmedValue = value.trim();
        // Try exact match first
        if (validSet.contains(trimmedValue)) {
            return trimmedValue;
        }
        // Try case-insensitive match
        Optional<String> matchedValue = validSet.stream()
            .filter(v -> v.equalsIgnoreCase(trimmedValue))
            .findFirst();
        if (matchedValue.isPresent()) {
            return matchedValue.get(); // Return the correctly cased value from the set
        }
        // Not found
        throw new IllegalArgumentException(String.format("Invalid %s: '%s'. Not found in reference data.", fieldName, value));
    }
}
