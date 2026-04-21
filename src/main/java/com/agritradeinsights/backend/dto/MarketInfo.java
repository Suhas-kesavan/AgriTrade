// --- dto/MarketInfo.java ---
package com.agritradeinsights.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Simplified DTO for Market selection lists.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MarketInfo {
    private Long id;
    private String name;
    // Include region if needed for display grouping
    // private String region;
}
