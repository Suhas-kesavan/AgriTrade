package com.agritradeinsights.backend.dto.content;

import com.agritradeinsights.backend.entity.enums.ContentStatus;
import com.agritradeinsights.backend.entity.enums.ContentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.URL;

/**
 * Data Transfer Object for creating or updating ContentInsight.
 * Uses Java camelCase fields; Jackson handles snake_case JSON from request.
 */
@Getter
@Setter
public class ContentInsightCreateUpdateDto {

    @NotBlank(message = "Title cannot be blank")
    @Size(max = 255, message = "Title cannot exceed 255 characters")
    private String title;

    // Optional: Allow providing slug, otherwise generate from title
    @Size(max = 255, message = "Slug cannot exceed 255 characters")
    // Add pattern validation for slug if needed: @Pattern(regexp = "^[a-z0-9-]+$")
    private String slug;

    // Body can be large or empty
    private String body;

    @NotNull(message = "Content type must be specified")
    private ContentType type;

    @NotNull(message = "Content status must be specified")
    private ContentStatus status;


    @Size(max = 100, message = "Region cannot exceed 100 characters")
    private String region; // <<< ADDED region field (Optional)

    @Size(max = 100) private String category; // Add category

    // --- NEW FIELDS ---
    @Size(max = 255)
    private String sourceName;

    @Size(max = 1000)
    private String summary;

    @URL
    @Size(max = 2048)
    private String externalUrl;




}
