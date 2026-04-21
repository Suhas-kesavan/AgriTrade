// --- dto/ReminderSummaryDto.java ---
package com.agritradeinsights.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO representing a summary of user reminders (upcoming/overdue counts).
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReminderSummaryDto {
    private long upcomingCount; // Mapped to upcoming_count
    private long overdueCount; // Mapped to overdue_count
}
