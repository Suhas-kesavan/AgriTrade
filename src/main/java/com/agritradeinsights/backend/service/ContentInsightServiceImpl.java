package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.ContentFilterDto;
import com.agritradeinsights.backend.dto.content.ContentInsightCreateUpdateDto;
import com.agritradeinsights.backend.dto.content.ContentInsightDto;
import com.agritradeinsights.backend.entity.ContentInsight;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.enums.ContentStatus;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.exception.UniqueConstraintViolationException; // Create this custom exception if needed
import com.agritradeinsights.backend.mapper.ContentInsightMapper;
import com.agritradeinsights.backend.repository.ContentInsightRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils; // Import StringUtils

import java.text.Normalizer;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
@Transactional
public class ContentInsightServiceImpl implements ContentInsightService {

    private static final Logger log = LoggerFactory.getLogger(ContentInsightServiceImpl.class);
    private static final Pattern NONLATIN = Pattern.compile("[^\\w-]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s]");
    private static final Pattern EDGESDHASHES = Pattern.compile("(^-|-$)");

    @Autowired private ContentInsightRepository contentRepository;
    @Autowired private ContentInsightMapper contentInsightMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentInsightMapper contentMapper;




    @Override
    @Transactional(readOnly = true)
    public Optional<ContentInsightDto> findByIdAdmin(Long id) {
        log.debug("Fetching content by ID (Admin): {}", id);
        return contentRepository.findById(id).map(contentInsightMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContentInsightDto> findBySlugPublic(String slug) {
        log.debug("Fetching public content by slug: {}", slug);
        return contentRepository.findBySlugAndStatus(slug, ContentStatus.PUBLISHED)
                .map(contentInsightMapper::toDto);
    }

    @Override
    public ContentInsightDto createContent(ContentInsightCreateUpdateDto createDto) {
        log.info("Creating new content with title: {}", createDto.getTitle());
        ContentInsight content = contentInsightMapper.toEntity(createDto);

        // Handle slug
        String slug = StringUtils.hasText(createDto.getSlug()) ? generateSlug(createDto.getSlug()) : generateSlug(createDto.getTitle());
        if (contentRepository.existsBySlug(slug)) {
            // Optionally append a suffix or throw error
            log.warn("Generated slug '{}' already exists, consider providing a unique slug.", slug);
            // For now, let's throw an exception or append timestamp (simpler: throw)
            throw new UniqueConstraintViolationException("ContentInsight", "slug", slug); // Create this exception
        }
        content.setSlug(slug);


        // Set author from security context
        User currentUser = getCurrentUser();
        content.setAuthor(currentUser);

        // Set publishedDate if status is PUBLISHED on creation
        if (content.getStatus() == ContentStatus.PUBLISHED) {
            content.setPublishedDate(Instant.now());
        } else {
            content.setPublishedDate(null); // Ensure it's null otherwise
        }

        ContentInsight savedContent = contentRepository.save(content);
        log.info("Content created successfully with ID: {} and Slug: {}", savedContent.getId(), savedContent.getSlug());
        return contentInsightMapper.toDto(savedContent);
    }


    @Override
    @Transactional(readOnly = true)
    public Page<ContentInsightDto> findAllPublic(ContentFilterDto filter, Pageable pageable) {
        log.debug("Fetching public content: filters={}, pageable={}", filter, pageable);

        Specification<ContentInsight> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Always filter by PUBLISHED status for public view
            predicates.add(cb.equal(root.get("status"), ContentStatus.PUBLISHED));

            // Optional filters from DTO
            if (filter.getType() != null) {
                predicates.add(cb.equal(root.get("type"), filter.getType()));
            }
            if (StringUtils.hasText(filter.getRegion())) {
                predicates.add(cb.equal(cb.lower(root.get("region")), filter.getRegion().toLowerCase()));
            }
            if (StringUtils.hasText(filter.getCategory())) {
                predicates.add(cb.equal(cb.lower(root.get("category")), filter.getCategory().toLowerCase()));
            }

            // --- NEW: Date Range Filter for publishedDate ---
            if (filter.getStartDate() != null) {
                // Convert LocalDate to Instant (start of day for the given date)
                Instant startInstant = filter.getStartDate().atStartOfDay().toInstant(ZoneOffset.UTC); // Or system default ZoneOffset
                predicates.add(cb.greaterThanOrEqualTo(root.get("publishedDate"), startInstant));
            }
            if (filter.getEndDate() != null) {
                // Convert LocalDate to Instant (end of day for the given date)
                // To include the whole end_date, we go to the start of the *next* day and use lessThan
                Instant endInstant = filter.getEndDate().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
                predicates.add(cb.lessThan(root.get("publishedDate"), endInstant));
            }
            // --- END Date Range Filter ---

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<ContentInsight> page = contentRepository.findAll(spec, pageable);
        // Decide whether to return full DTO or SummaryDTO for list views
        // For a news feed, summary is often better.
        // If using summary, ensure your ContentInsightMapper has toSummaryDtoList or map Page content
        // return page.map(contentMapper::toSummaryDto);
        return page.map(contentMapper::toDto); // Using full DTO for now as per previous setup
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ContentInsightDto> findAllAdmin(Pageable pageable) {
        // TODO: Add filtering for Admin view as well, using a similar ContentFilterDto
        log.debug("Fetching admin content page: {}", pageable);
        Page<ContentInsight> page = contentRepository.findAll(pageable);
        return page.map(contentMapper::toDto);
    }



    @Override
    public ContentInsightDto updateContent(Long id, ContentInsightCreateUpdateDto updateDto) {
        log.info("Updating content with ID: {}", id);
        ContentInsight existingContent = contentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ContentInsight", "id", id));

        // Check if status changes to PUBLISHED
        boolean becomingPublished = updateDto.getStatus() == ContentStatus.PUBLISHED && existingContent.getStatus() != ContentStatus.PUBLISHED;
        boolean becomingUnpublished = updateDto.getStatus() != ContentStatus.PUBLISHED && existingContent.getStatus() == ContentStatus.PUBLISHED;

        // Update basic fields using mapper (ignores author, id, timestamps, slug etc.)
        contentInsightMapper.updateEntityFromDto(updateDto, existingContent);

        // --- REMOVE SLUG UPDATE LOGIC ---
        /*
         // Handle slug update carefully - generally not advised unless necessary
         if (StringUtils.hasText(updateDto.getSlug())) {
             String newSlug = generateSlug(updateDto.getSlug());
             if (!newSlug.equals(existingContent.getSlug())) {
                 if (contentRepository.existsBySlugAndIdNot(newSlug, id)) {
                    throw new UniqueConstraintViolationException("ContentInsight", "slug", newSlug);
                 }
                 existingContent.setSlug(newSlug);
                 log.debug("Updating slug for content ID {} to '{}'", id, newSlug);
             }
         }
         */
        // --- END OF REMOVED SLUG UPDATE LOGIC ---


        // Set publishedDate based on status change
        if (becomingPublished) {
            existingContent.setPublishedDate(Instant.now());
            log.debug("Setting publishedDate for content ID {}", id);
        } else if (becomingUnpublished) {
            existingContent.setPublishedDate(null); // Clear date if unpublished
            log.debug("Clearing publishedDate for content ID {}", id);
        }

        ContentInsight updatedContent = contentRepository.save(existingContent);
        log.info("Content updated successfully for ID: {}", updatedContent.getId());
        return contentInsightMapper.toDto(updatedContent);
    }
    @Override
    public void deleteContent(Long id) {
        log.warn("Deleting content with ID: {}", id); // Use WARN for destructive actions
        ContentInsight content = contentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ContentInsight", "id", id));
        contentRepository.delete(content);
        log.info("Content deleted successfully for ID: {}", id);
        // Consider soft delete instead by adding an 'isDeleted' flag or using status 'ARCHIVED'
    }

    // Helper to get current user - Reuse from previous steps
    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("Cannot determine current authenticated user.");
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetailsImpl) {
            Long userId = ((UserDetailsImpl) principal).getId();
            // Using getReferenceById is sufficient if only setting the foreign key relationship
            return userRepository.getReferenceById(userId);
        } else {
            // This case might occur with different authentication types
            log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
            throw new IllegalStateException("Unexpected principal type in security context.");
        }
    }

    // Simple Slug Generation Utility
    private User getCurrentUserEntity() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("Cannot determine current authenticated user.");
        }
        Object principal = authentication.getPrincipal();
        Long userId;
        if (principal instanceof UserDetailsImpl) {
            userId = ((UserDetailsImpl) principal).getId();
        } else {
            log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
            throw new IllegalStateException("Unexpected principal type in security context.");
        }
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User (current)", "id from security context", userId));
    }

    private String generateSlug(String input) {
        if (input == null || input.isBlank()) {
            return "content-" + Instant.now().toEpochMilli();
        }
        String nowhitespace = WHITESPACE.matcher(input).replaceAll("-");
        String normalized = Normalizer.normalize(nowhitespace, Normalizer.Form.NFD);
        String slug = NONLATIN.matcher(normalized).replaceAll("");
        slug = EDGESDHASHES.matcher(slug).replaceAll("");
        return slug.toLowerCase(Locale.ENGLISH);
    }

}
