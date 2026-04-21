package com.agritradeinsights.backend.dto.users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO for representing and validating Unit data.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UnitDto {

    private Long id; // Included in response, ignored in creation

    @NotBlank(message = "Unit name cannot be blank")
    @Size(max = 50, message = "Unit name must be less than 50 characters")
    private String name; // e.g., "Quintal", "Tonne"

    @Size(max = 20, message = "Abbreviation must be less than 20 characters")
    private String abbreviation; // e.g., "qtl", "t"
}
