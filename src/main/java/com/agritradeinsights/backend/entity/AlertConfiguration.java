package com.agritradeinsights.backend.entity;

import com.agritradeinsights.backend.entity.enums.AlertCondition;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "alert_configurations", indexes = {
    @Index(name = "idx_alertconfig_user_active", columnList = "user_id, is_active") // Index for fetching user's active alerts
})
@Getter
@Setter
@NoArgsConstructor
public class AlertConfiguration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // The user who owns this alert

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crop_variety_id", nullable = false)
    private CropVariety cropVariety; // The crop variety to monitor

    // Market is optional - null means alert applies to the crop variety in any market
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "market_id", nullable = true)
    private Market market; // Optional: specific market to monitor

    @NotNull(message = "Price threshold must be provided")
    @Positive(message = "Price threshold must be positive")
    @Column(name = "price_threshold", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceThreshold;

    @NotNull(message = "Alert condition (ABOVE/BELOW) must be specified")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AlertCondition condition; // ABOVE or BELOW

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true; // Default to active

    // Fields for tracking last triggered time, notification sent etc. could be added later

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "last_triggered_at", nullable = true)
    private Instant lastTriggeredAt; // Timestamp when the alert was last successfully triggered


    // --- equals() and hashCode() ---
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AlertConfiguration that = (AlertConfiguration) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : getClass().hashCode();
    }
}
