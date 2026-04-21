package com.agritradeinsights.backend.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * DTO to hold filter criteria for querying Settings (Admin view).
 * Fields are camelCase, corresponding query parameters will be snake_case.
 */
@Getter
@Setter
public class SettingFilterDto {

    private String keyPrefix; // Filter by setting_key starting with...
    private String descriptionContains; // Filter by description containing...
    private Boolean editable; // Filter by editable status (true or false)

    // Add other potential filters if needed
}
