package com.agritradeinsights.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank; // Add validation if used for create
import jakarta.validation.constraints.Size;     // Add validation if used for create

import java.time.Instant;

/**
 * DTO for representing a Setting. Includes editable flag.
 * Java fields are camelCase. Jackson handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SettingDto {

    @NotBlank(groups = CreateValidation.class) // Example validation group for create
    @Size(max = 100, groups = CreateValidation.class)
    private String settingKey; // Corresponds to setting_key in JSON

    private String settingValue; // Corresponds to setting_value in JSON

    @Size(max = 255, groups = CreateValidation.class) // Optional validation
    private String description;

    private boolean editable = true; // Corresponds to is_editable in JSON

    private Instant updatedAt; // Corresponds to updated_at in JSON

    // Validation group interface (define once, e.g., in a validation package)
    public interface CreateValidation {}
}
