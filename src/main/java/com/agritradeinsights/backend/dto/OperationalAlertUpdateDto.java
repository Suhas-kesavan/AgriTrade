// --- dto/OperationalAlertUpdateDto.java (Request for PUT) ---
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
public class OperationalAlertUpdateDto {
    @Size(max = 255)
    private String title; // All fields optional for update
    private String description;
    private AlertSeverity severity;
    private AlertStatus status;
    @Size(max = 100)
    private String targetRegion;
    private ERole targetUserRole;
    @Future(message = "Expiry date must be in the future, or null to remove expiry")
    private Instant expiresAt; // Allow null to clear expiry
}
