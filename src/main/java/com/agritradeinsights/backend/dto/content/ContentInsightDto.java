// --- dto/ContentInsightDto.java (Response DTO - Add new fields) ---
package com.agritradeinsights.backend.dto.content;

import com.agritradeinsights.backend.entity.enums.ContentStatus;
import com.agritradeinsights.backend.entity.enums.ContentType;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ContentInsightDto { // This DTO will be used for the /api/news/feed response
    private Long id;
    private String slug; // Can be used if internal, or for linking to detail page
    private String title;
    private String body; // Full body for detail view, summary for list view
    private ContentType type;
    private ContentStatus status;
    private Instant publishedDate;
    private Long authorId;
    private String authorName;
    private String region;
    private String category; // Added category

    // --- NEW FIELDS ---
    private String sourceName; // Mapped from source_name
    private String summary;    // Mapped from summary (or short_description)
    private String externalUrl; // Mapped from url (external_url)
    // For categories/regions as arrays, backend DTO would need List<String>
    // For now, assuming single category/region strings from entity are sufficient
    // private List<String> categories;
    // private List<String> regions;


    private Instant createdAt;
    private Instant updatedAt;
}
