   package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.ForecastDto;
import com.agritradeinsights.backend.entity.CropVariety;
import com.agritradeinsights.backend.entity.MarketData;
import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.repository.CropVarietyRepository; // To get variety name
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service // Register as a Spring bean
public class SimpleMovingAverageForecaster implements InternalForecastingEngine {

    private static final Logger log = LoggerFactory.getLogger(SimpleMovingAverageForecaster.class);
    private static final int MOVING_AVERAGE_PERIOD = 7; // Example: Use last 7 data points

    @Autowired
    private CropVarietyRepository varietyRepository; // Needed to get variety name for DTO

    @Override
    public Optional<ForecastDto> generateForecast(Long cropVarietyId, LocalDate targetDate, List<MarketData> historicalData) {
        log.debug("Generating internal forecast (SMA) for variety {} targeting {}", cropVarietyId, targetDate);

        // --- Forecast Price ---
        // Filter for relevant PRICE data, sort by date descending, take latest N
        List<BigDecimal> recentPrices = historicalData.stream()
                .filter(d -> d.getDataType() == MarketDataType.PRICE && d.getPrice() != null)
                .sorted(Comparator.comparing(MarketData::getDate).reversed())
                .limit(MOVING_AVERAGE_PERIOD)
                .map(MarketData::getPrice)
                .collect(Collectors.toList());

        Optional<BigDecimal> predictedPrice = calculateAverage(recentPrices);

        // --- Forecast Volume (e.g., Sales) ---
         // Filter for relevant SALES data, sort by date descending, take latest N
        List<BigDecimal> recentVolumes = historicalData.stream()
                .filter(d -> d.getDataType() == MarketDataType.SALES && d.getVolume() != null)
                .sorted(Comparator.comparing(MarketData::getDate).reversed())
                .limit(MOVING_AVERAGE_PERIOD)
                .map(MarketData::getVolume)
                .collect(Collectors.toList());

         Optional<BigDecimal> predictedVolume = calculateAverage(recentVolumes);


        // If we couldn't predict either, maybe return empty
        if (predictedPrice.isEmpty() && predictedVolume.isEmpty()) {
            log.warn("Not enough historical data for SMA forecast for variety {}", cropVarietyId);
            return Optional.empty();
        }

        // Get variety name for the DTO
        String varietyName = varietyRepository.findById(cropVarietyId)
                                            .map(CropVariety::getName)
                                            .orElse("Unknown Variety");

        ForecastDto forecastDto = new ForecastDto();
        forecastDto.setCropVarietyId(cropVarietyId);
        forecastDto.setCropVarietyName(varietyName);
        forecastDto.setForecastDate(LocalDate.now()); // Forecast generated today
        forecastDto.setTargetDate(targetDate);
        forecastDto.setPredictedPrice(predictedPrice.orElse(null)); // Set if present
        forecastDto.setPredictedVolume(predictedVolume.orElse(null)); // Set if present
        forecastDto.setModelUsed("Internal SMA-" + MOVING_AVERAGE_PERIOD);
        // Confidence score for SMA is tricky, maybe leave null or set a fixed low value
        forecastDto.setConfidenceScore(BigDecimal.valueOf(0.5)); // Example fixed confidence

        log.info("Generated internal forecast (SMA) for variety {}: Price={}, Volume={}",
                 cropVarietyId, forecastDto.getPredictedPrice(), forecastDto.getPredictedVolume());

        return Optional.of(forecastDto);
    }

    private Optional<BigDecimal> calculateAverage(List<BigDecimal> values) {
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = sum.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP); // Scale 2 for price
         // Adjust scale if needed for volume
        return Optional.of(average);
    }
}
