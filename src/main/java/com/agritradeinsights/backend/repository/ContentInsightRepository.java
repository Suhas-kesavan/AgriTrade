package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.ContentInsight;
import com.agritradeinsights.backend.entity.enums.ContentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor; // For complex filtering later
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ContentInsightRepository extends JpaRepository<ContentInsight, Long>, JpaSpecificationExecutor<ContentInsight> {

    /**
     * Finds content by its unique slug.
     */
    Optional<ContentInsight> findBySlug(String slug);

    /**
     * Finds content by status (e.g., find all PUBLISHED). Supports pagination.
     */
    Page<ContentInsight> findByStatus(ContentStatus status, Pageable pageable);

    /**
    * Finds content by slug and status. Useful for public view.
    */
    Optional<ContentInsight> findBySlugAndStatus(String slug, ContentStatus status);

    // Add other finders as needed (e.g., findByTypeAndStatus)

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String newSlug, Long id);


    long countByStatus(ContentStatus status); // Verify this exists (added for StatsService)
}
