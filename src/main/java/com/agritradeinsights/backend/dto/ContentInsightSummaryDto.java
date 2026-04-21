package com.agritradeinsights.backend.dto;
import com.agritradeinsights.backend.entity.enums.ContentType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.List; // For potential categories/regions arrays

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ContentInsightSummaryDto { // This will be used by NewsFeedPage
    private Long id;
    // private String slug; // Frontend NewsItemView doesn't have slug, but has url
    private String title;
    private String sourceName; // Matches NewsItemView.source_name
    private String summary;    // Matches NewsItemView.summary
    private String url;        // Matches NewsItemView.url (will map from externalUrl)
    private Instant publishedDate; // Matches NewsItemView.published_date
    // Optional: if category/region are single strings on entity
    private String category;
    private String region;
    // Optional: if categories/regions are collections
    // private List<String> categories;
    // private List<String> regions;
    private ContentType type; // Keep type for potential internal filtering/display
}
