package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.ContentFilterDto; // Import Filter DTO
import com.agritradeinsights.backend.dto.content.ContentInsightCreateUpdateDto;
import com.agritradeinsights.backend.dto.content.ContentInsightDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

/**
 * Service interface for managing ContentInsight entities.
 */
public interface ContentInsightService {

    /**
     * Finds published content based on filter criteria, paginated.
     * @param filter DTO containing filter criteria (type, region, category). Status is implicitly PUBLISHED.
     * @param pageable Pagination information.
     * @return A Page of published ContentInsightDto matching filters.
     */
    Page<ContentInsightDto> findAllPublic(ContentFilterDto filter, Pageable pageable); // Updated signature

    /**
     * Finds all content (any status), paginated. Requires ADMIN role.
     * TODO: Add filtering for Admin view as well?
     * @param pageable Pagination information.
     * @return A Page of ContentInsightDto.
     */
    Page<ContentInsightDto> findAllAdmin(Pageable pageable);

    /**
     * Finds content by ID. Requires ADMIN role.
     * @param id The ID of the content.
     * @return Optional containing ContentInsightDto if found.
     */
    Optional<ContentInsightDto> findByIdAdmin(Long id);

    /**
     * Finds published content by its slug.
     * @param slug The slug of the content.
     * @return Optional containing ContentInsightDto if found and published.
     */
    Optional<ContentInsightDto> findBySlugPublic(String slug);

    /**
     * Creates new content. Assigns current user as author. Handles slug generation/validation.
     * @param createDto DTO containing data for the new content.
     * @return The created ContentInsightDto.
     */
    ContentInsightDto createContent(ContentInsightCreateUpdateDto createDto);

    /**
     * Updates existing content. Handles status changes and publishedDate.
     * @param id The ID of the content to update.
     * @param updateDto DTO containing updated data.
     * @return The updated ContentInsightDto.
     */
    ContentInsightDto updateContent(Long id, ContentInsightCreateUpdateDto updateDto);

    /**
     * Deletes content by ID.
     * @param id The ID of the content to delete.
     */
    void deleteContent(Long id);
}
