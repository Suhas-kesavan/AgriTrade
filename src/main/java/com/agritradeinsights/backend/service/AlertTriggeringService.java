package com.agritradeinsights.backend.service;

/**
 * Service interface for checking and triggering price alerts.
 */
public interface AlertTriggeringService {

    /**
     * Checks all active alert configurations against the latest market data
     * and triggers notifications if conditions are met and the alert hasn't
     * been triggered recently.
     */
    void checkAndTriggerAlerts();
}
