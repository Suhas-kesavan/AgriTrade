
// --- dto/CropVarietyInfo.java ---
package com.agritradeinsights.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Simplified DTO for Crop Variety selection lists.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CropVarietyInfo {
    private Long id;
    private String name;
    // Include cropName if needed for display grouping
    // private String cropName;
}
