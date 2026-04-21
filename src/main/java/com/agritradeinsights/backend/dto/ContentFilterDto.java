package com.agritradeinsights.backend.dto;

import com.agritradeinsights.backend.entity.enums.ContentStatus;
import com.agritradeinsights.backend.entity.enums.ContentType;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat; // Import
import java.time.LocalDate; // Import

/**
 * DTO to hold filter criteria for querying ContentInsight entries.
 */
@Getter
@Setter
public class ContentFilterDto {

    private ContentStatus status;
    private ContentType type;
    private String region;
    private String category;

    // --- NEW FIELDS for Date Range ---
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate; // Mapped from start_date

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;   // Mapped from end_date
}
