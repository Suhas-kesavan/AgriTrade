// --- dto/OperationalAlertCreateDto.java (Request for POST) ---
package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.AlertSeverity;
import com.agritradeinsights.backend.entity.enums.AlertStatus;
import com.agritradeinsights.backend.entity.enums.ERole;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Getter
@Setter
public class OperationalAlertCreateDto {
    @NotBlank @Size(max = 255)
    private String title;
    private String description;
    @NotNull
    private AlertSeverity severity;
    @Size(max = 100)
    private String targetRegion; // Optional
    private ERole targetUserRole; // Optional (send string like "ROLE_FARMER")
    @NotNull // Default to DRAFT or ACTIVE? Let's say service sets default if not provided
    private AlertStatus status = AlertStatus.DRAFT; // Default for creation
    @Future(message = "Expiry date must be in the future") // Optional
    private Instant expiresAt;
}
