package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.entity.AlertConfiguration;
import com.agritradeinsights.backend.entity.MarketData;
import com.agritradeinsights.backend.entity.enums.AlertCondition;
import com.agritradeinsights.backend.entity.enums.MarketDataType;
import com.agritradeinsights.backend.repository.AlertConfigurationRepository;
import com.agritradeinsights.backend.repository.MarketDataRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest; // Use PageRequest for limiting results
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional; // Use transactional for updates

import java.math.BigDecimal;
import java.time.Duration; // Import Duration
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class AlertTriggeringServiceImpl implements AlertTriggeringService {

    private static final Logger log = LoggerFactory.getLogger(AlertTriggeringServiceImpl.class);
    // Define cooldown period to prevent re-triggering too soon (e.g., 23 hours)
    private static final Duration ALERT_COOLDOWN = Duration.ofHours(23);

    @Autowired private AlertConfigurationRepository alertRepository;
    @Autowired private MarketDataRepository marketDataRepository;
    @Autowired private EmailService emailService; // Inject email service for notifications

    @Override
    @Transactional // Make method transactional as we might update alerts
    public void checkAndTriggerAlerts() {
        log.info("Starting alert check cycle...");
        List<AlertConfiguration> activeAlerts = alertRepository.findAllByIsActiveTrue();
        int triggeredCount = 0;

        for (AlertConfiguration alert : activeAlerts) {
            // 1. Check Cooldown period
            if (alert.getLastTriggeredAt() != null &&
                alert.getLastTriggeredAt().isAfter(Instant.now().minus(ALERT_COOLDOWN))) {
                // log.debug("Alert ID {} is within cooldown period. Skipping.", alert.getId());
                continue; // Skip if triggered recently
            }

            // 2. Find latest relevant price data
            Optional<MarketData> latestPriceDataOpt;
            PageRequest latestFirst = PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "date"));

            if (alert.getMarket() != null) {
                // Market specific alert
                latestPriceDataOpt = marketDataRepository.findFirstByCropVarietyIdAndMarketIdAndDataTypeAndPriceNotNull(
                        alert.getCropVariety().getId(),
                        alert.getMarket().getId(),
                        MarketDataType.PRICE,
                        latestFirst).stream().findFirst(); // Add this method to repo
            } else {
                // Alert for any market for this crop variety
                latestPriceDataOpt = marketDataRepository.findFirstByCropVarietyIdAndDataTypeAndPriceNotNull(
                        alert.getCropVariety().getId(),
                        MarketDataType.PRICE,
                        latestFirst).stream().findFirst(); // Add this method overload to repo
            }

            if (latestPriceDataOpt.isEmpty()) {
                // log.debug("No recent price data found for alert ID {}. Skipping.", alert.getId());
                continue; // Skip if no price data found
            }

            // 3. Compare price and condition
            MarketData latestPriceData = latestPriceDataOpt.get();
            BigDecimal currentPrice = latestPriceData.getPrice();
            BigDecimal threshold = alert.getPriceThreshold();
            AlertCondition condition = alert.getCondition();
            boolean conditionMet = false;

            if (condition == AlertCondition.ABOVE && currentPrice.compareTo(threshold) > 0) {
                conditionMet = true;
            } else if (condition == AlertCondition.BELOW && currentPrice.compareTo(threshold) < 0) {
                conditionMet = true;
            }

            // 4. Trigger if condition met and not on cooldown
            if (conditionMet) {
                log.info("TRIGGERING Alert ID {}: Crop Var='{}', Market='{}', Condition={}, Threshold={}, Current Price={}",
                         alert.getId(), alert.getCropVariety().getName(),
                         alert.getMarket() != null ? alert.getMarket().getName() : "Any",
                         condition, threshold, currentPrice);

                // --- Send Notification ---
                // TODO: Implement more robust notification logic (user preferences etc.)
                try {
                     String subject = String.format("AgriTradeInsights Alert: %s Price Alert", alert.getCropVariety().getName());
                     String text = String.format(
                         "Hello %s,\n\n" +
                         "Price alert triggered for %s%s.\n" +
                         "Condition: Price %s %.2f\n" +
                         "Current Price (%s): %.2f%s\n\n" +
                         "Check the platform for more details.\n\n" +
                         "Regards,\nThe AgriTradeInsights Team",
                         alert.getUser().getFirstName() != null ? alert.getUser().getFirstName() : "User",
                         alert.getCropVariety().getName(),
                         alert.getMarket() != null ? " in market " + alert.getMarket().getName() : "",
                         alert.getCondition().name().toLowerCase(),
                         alert.getPriceThreshold(),
                         latestPriceData.getDate(),
                         currentPrice,
                          latestPriceData.getUnit() != null ? " per " + latestPriceData.getUnit().getName() : "" // Add unit if available
                     );
                     emailService.sendSimpleMessage(alert.getUser().getEmail(), subject, text);
                } catch (Exception e) {
                     log.error("Failed to send alert notification email for alert ID {}: {}", alert.getId(), e.getMessage());
                     // Decide if alert should still be marked as triggered if notification fails
                }

                // --- Update Alert Status ---
                alert.setLastTriggeredAt(Instant.now());
                alertRepository.save(alert); // Update the alert in the database
                triggeredCount++;
            }
        }
        log.info("Finished alert check cycle. Triggered {} alerts.", triggeredCount);
    }
}
