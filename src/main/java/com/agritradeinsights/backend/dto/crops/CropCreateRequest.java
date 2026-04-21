package com.agritradeinsights.backend.dto.crops;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.URL; // If validating URL on input

@Getter @Setter
public class CropCreateRequest {
    @NotBlank @Size(max = 100) private String name;
    @Size(max = 255) private String description;
    @Size(max = 50) private String category;
    @Size(max = 2048) @URL // Optional: Allow setting URL during creation
    private String imageUrl;
}
