package com.agritradeinsights.backend.dto;

import lombok.Getter;
import lombok.Setter;
// No validation needed here unless value has specific constraints

/**
 * DTO for updating a Setting's value.
 * Java field is camelCase. Jackson handles snake_case JSON.
 */
@Getter
@Setter
public class SettingUpdateDto {
    // Only the value needs to be provided for update
    private String settingValue; // Corresponds to setting_value in JSON
}
