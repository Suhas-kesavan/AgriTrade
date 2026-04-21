package com.agritradeinsights.backend.dto.market;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO for representing and validating Market data.
 * Java fields use camelCase. Jackson config handles snake_case JSON.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MarketDto {

    private Long id; // Included in response, ignored in creation

    @NotBlank(message = "Market name cannot be blank")
    @Size(max = 150, message = "Market name must be less than 150 characters")
    private String name;

    @Size(max = 100, message = "Location must be less than 100 characters")
    private String location; // e.g., City

    @Size(max = 100, message = "Region must be less than 100 characters")
    private String region; // e.g., State, Zone

    @Size(max = 50, message = "Market type must be less than 50 characters")
    private String type; // e.g., Wholesale, Retail
}
