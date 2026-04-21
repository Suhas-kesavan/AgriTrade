// --- dto/ReminderDto.java ---
package com.agritradeinsights.backend.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/**
 * DTO for representing a Reminder to the user.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReminderDto {
    private Long id;
    private String message;
    private LocalDate dueDate; // Mapped to due_date
    private boolean completed; // Mapped to is_completed
    private Instant createdAt; // Mapped to created_at
}
