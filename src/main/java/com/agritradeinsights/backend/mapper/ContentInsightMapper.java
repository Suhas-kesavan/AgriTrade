package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.ContentInsightSummaryDto;
import com.agritradeinsights.backend.dto.content.ContentInsightCreateUpdateDto;
import com.agritradeinsights.backend.dto.content.ContentInsightDto;
import com.agritradeinsights.backend.entity.ContentInsight;
import com.agritradeinsights.backend.entity.User;
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper for converting between ContentInsight entity and its DTOs.
 * Assumes Entity and DTO use matching camelCase field names in Java.
 */

@Mapper(componentModel = "spring")
public interface ContentInsightMapper {

    // --- Entity to DTO mapping ---
    @Mappings({
            @Mapping(source = "author.id", target = "authorId"),
            @Mapping(target = "authorName", expression = "java(mapAuthorName(entity.getAuthor()))")
            // sourceName, summary, externalUrl, category, region map by name
    })
    ContentInsightDto toDto(ContentInsight entity);

    List<ContentInsightDto> toDtoList(List<ContentInsight> entities);

    // --- Create DTO to Entity mapping ---
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "author", ignore = true),
            @Mapping(target = "publishedDate", ignore = true),
            @Mapping(target = "createdAt", ignore = true),
            @Mapping(target = "updatedAt", ignore = true)
            // title, slug, body, type, status, region, category, sourceName, summary, externalUrl map by name
    })
    ContentInsight toEntity(ContentInsightCreateUpdateDto dto);

    // --- Update existing entity from DTO ---
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "author", ignore = true),
            @Mapping(target = "publishedDate", ignore = true),
            @Mapping(target = "createdAt", ignore = true),
            @Mapping(target = "updatedAt", ignore = true),
            @Mapping(target = "slug", ignore = true)
            // title, body, type, status, region, category, sourceName, summary, externalUrl map by name
    })
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(ContentInsightCreateUpdateDto dto, @MappingTarget ContentInsight entity);

    // --- Entity to Summary DTO mapping (for News Feed) ---
    @Mappings({
            @Mapping(source = "externalUrl", target = "url"), // Map externalUrl to url for NewsItemView
            // sourceName, summary, publishedDate, title, id, type, category, region map by name
            @Mapping(target = "sourceName", ignore = true) // Not in NewsItemView
    })
    ContentInsightSummaryDto toSummaryDto(ContentInsight entity);

    List<ContentInsightSummaryDto> toSummaryDtoList(List<ContentInsight> entities); // For Page mapping

    // Default method to safely map author name
    default String mapAuthorName(User author) {
        if (author == null) {
            return null;
        }
        // Combine names, handle potential nulls gracefully
        String firstName = author.getFirstName() != null ? author.getFirstName() : "";
        String lastName = author.getLastName() != null ? author.getLastName() : "";
        String fullName = (firstName + " " + lastName).trim();
        return fullName.isEmpty() ? author.getEmail() : fullName; // Fallback to email if no name
    }


}
