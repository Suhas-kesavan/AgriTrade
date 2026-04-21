package com.agritradeinsights.backend.config; // Use your config package

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import javax.sql.DataSource; // Ensure DataSource is imported

/**
 * Configures ShedLock for distributed scheduler task locking using a database table.
 */
@Configuration
// Enable ShedLock's proxy mechanism. Sets a default max lock time.
@EnableSchedulerLock(defaultLockAtMostFor = "PT30S") // Default lock held for max 30 seconds
public class SchedulerLockConfig {

    private static final Logger log = LoggerFactory.getLogger(SchedulerLockConfig.class);

    /**
     * Defines the LockProvider bean which tells ShedLock how to acquire and release locks.
     * Uses the application's DataSource and the shedlock table.
     *
     * @param dataSource The application's configured DataSource (auto-injected by Spring).
     * @return A configured JdbcTemplateLockProvider instance.
     */
    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        log.info("Configuring ShedLock LockProvider using JDBC Template...");

        // Configure the JDBC provider
        JdbcTemplateLockProvider.Configuration config = JdbcTemplateLockProvider.Configuration
            .builder()
            // Provide a JdbcTemplate instance configured with the application's DataSource
            .withJdbcTemplate(new JdbcTemplate(dataSource))
            // Use the database server's time for locking timestamps (recommended)
            .usingDbTime()
            // Specify the table name (defaults to 'shedlock' if omitted)
            // .withTableName("custom_shedlock_table_name")
            .build();

         // Note: Automatic table creation (.withCreateTableOption(...)) is possible
         // but NOT recommended for production or shared projects. Use migrations.

        return new JdbcTemplateLockProvider(config);
    }
}
