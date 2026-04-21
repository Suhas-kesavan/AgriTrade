package com.agritradeinsights.backend.entity;

import com.agritradeinsights.backend.entity.enums.AlertSeverity;
import com.agritradeinsights.backend.entity.enums.AlertStatus;
import com.agritradeinsights.backend.entity.enums.ERole; // Assuming ERole for targetUserRole
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "operational_alerts", indexes = {
    @Index(name = "idx_opalert_status_region_role", columnList = "status, target_region, target_user_role"),
    @Index(name = "idx_opalert_expires_at", columnList = "expires_at")
})
@Getter
@Setter
@NoArgsConstructor
public class OperationalAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, length = 255)
    private String title;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertSeverity severity;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertStatus status = AlertStatus.DRAFT; // Default to DRAFT

    @Size(max = 100)
    @Column(name = "target_region", length = 100, nullable = true)
    private String targetRegion; // Nullable: if null, applies to all regions

    // Store target role as string, can map to ERole. Nullable: if null, applies to all roles.
    @Enumerated(EnumType.STRING)
    @Column(name = "target_user_role", length = 30, nullable = true)
    private ERole targetUserRole;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issued_by_user_id", nullable = false)
    private User issuedBy; // Admin or Officer who created the alert

    @Column(name = "expires_at", nullable = true)
    private Instant expiresAt; // Optional: when the alert automatically becomes inactive/archived

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // --- equals() and hashCode() ---
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        OperationalAlert that = (OperationalAlert) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : getClass().hashCode();
    }
}
