// dto/TimeSeriesDataPointDto.java
package com.agritradeinsights.backend.dto;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter @AllArgsConstructor
public class TimeSeriesDataPointDto {
    private String date; // Date string (e.g., "YYYY-MM-DD" or "YYYY-WW")
    private long count;
}
