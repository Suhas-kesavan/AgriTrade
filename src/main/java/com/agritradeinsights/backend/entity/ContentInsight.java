package com.agritradeinsights.backend.entity;

import com.agritradeinsights.backend.entity.enums.ContentStatus;
import com.agritradeinsights.backend.entity.enums.ContentType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.validator.constraints.URL; // For externalUrl validation

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "content_insights", indexes = {
        @Index(name = "idx_content_slug", columnList = "slug", unique = true),
        @Index(name = "idx_content_status", columnList = "status"),
        @Index(name = "idx_content_type", columnList = "type"),
        @Index(name = "idx_content_region", columnList = "region"),
        @Index(name = "idx_content_category", columnList = "category"), // Add index for category
        @Index(name = "idx_content_published_date", columnList = "published_date") // Add index for published_date
})
@Getter
@Setter
@NoArgsConstructor
public class ContentInsight {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank @Size(max = 255) @Column(nullable = false, unique = true, length = 255)
    private String slug;

    @NotBlank @Size(max = 255) @Column(nullable = false, length = 255)
    private String title;

    @Lob @Column(name = "body", columnDefinition = "TEXT")
    private String body;

    @NotNull @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ContentType type; // e.g., INSIGHT, NEWS

    @NotNull @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ContentStatus status = ContentStatus.DRAFT;

    @Column(name = "published_date")
    private Instant publishedDate;

    @NotNull @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Size(max = 100) @Column(length = 100, nullable = true)
    private String region; // Existing field

    @Size(max = 100) @Column(length = 100, nullable = true) // For filtering news by category
    private String category; // Existing field from ContentFilterDto, ensure it's on entity

    // --- NEW FIELDS for NewsItemView ---
    @Size(max = 255) @Column(name = "source_name", length = 255, nullable = true)
    private String sourceName; // e.g., "Reuters", "Local Times"

    @Size(max = 1000) @Column(length = 1000, nullable = true) // Max length for summary
    private String summary;    // Short summary for the news item

    @URL @Size(max = 2048) @Column(name = "external_url", length = 2048, nullable = true)
    private String externalUrl; // Link to the full external article
    // --- END NEW FIELDS ---

    @CreationTimestamp @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ContentInsight that = (ContentInsight) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : getClass().hashCode();
    }
}
