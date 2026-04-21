package com.agritradeinsights.backend.scheduler;

import com.agritradeinsights.backend.service.AlertTriggeringService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock; // Import ShedLock annotation
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AlertScheduler {

    private static final Logger log = LoggerFactory.getLogger(AlertScheduler.class);

    @Autowired
    private AlertTriggeringService alertTriggeringService;

    /**
     * Scheduled task to periodically check for and trigger price alerts.
     * Runs every hour at the top of the hour. Example: 0 * * * * *
     * Use fixedRate for fixed interval e.g., fixedRate = 3600000 (1 hour)
     * ShedLock ensures this only runs on one instance in a clustered environment.
     */
    @Scheduled(cron = "0 0 * * * *") // Run hourly at minute 0
    // Name must be unique, lock for at least duration of expected run + buffer, at most slightly less than schedule frequency
    @SchedulerLock(name = "checkAndTriggerAlertsTask", lockAtMostFor = "PT55M", lockAtLeastFor = "PT1M")
    public void scheduleAlertChecks() {
        log.info("Scheduler running: checkAndTriggerAlertsTask");
        try {
            alertTriggeringService.checkAndTriggerAlerts();
        } catch (Exception e) {
             log.error("Error during scheduled alert check execution: {}", e.getMessage(), e);
             // Catch exceptions here so one failed run doesn't stop future scheduled runs
        }
    }
}
