// --- dto/OperationalAlertDto.java (Response DTO, matches AlertItemView) ---
package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.AlertSeverity;
import com.agritradeinsights.backend.entity.enums.AlertStatus;
import com.agritradeinsights.backend.entity.enums.ERole;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Getter
@Setter
public class OperationalAlertDto {
    private Long id;
    private String title;
    private String description; // Optional in frontend, but good to have
    private AlertSeverity severity;
    private AlertStatus status;
    private String targetRegion; // Mapped from target_region
    private Instant createdAt;    // Mapped from created_at
    private Instant updatedAt;    // Mapped from updated_at
    private String issuedByName; // Mapped from issued_by_name (denormalized)
    private Instant expiresAt;    // Mapped from expires_at
}
