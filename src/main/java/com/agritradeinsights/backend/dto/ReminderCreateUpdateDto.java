// --- dto/ReminderCreateUpdateDto.java ---
package com.agritradeinsights.backend.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * DTO for creating or updating a Reminder.
 * Java fields use camelCase. Jackson handles snake_case JSON request body.
 */
@Getter
@Setter
public class ReminderCreateUpdateDto {

    @NotBlank(message = "Reminder message cannot be blank")
    @Size(max = 500, message = "Reminder message cannot exceed 500 characters")
    private String message;

    @NotNull(message = "Due date must be provided")
    // Optional: @FutureOrPresent(message = "Due date must be today or in the future")
    private LocalDate dueDate; // Mapped from due_date

    // Optional: Allow updating completion status via this DTO?
    // Let's handle completion via a separate endpoint or logic for simplicity.
    // private Boolean completed; // Mapped from is_completed
}
