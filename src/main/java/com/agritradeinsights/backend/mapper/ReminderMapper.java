package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.ReminderCreateUpdateDto;
import com.agritradeinsights.backend.dto.ReminderDto;
import com.agritradeinsights.backend.entity.Reminder;
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper for Reminder entity and its DTOs.
 */
@Mapper(componentModel = "spring")
public interface ReminderMapper {

    // --- Entity to Response DTO ---
    // Fields map by name (id, message, dueDate, completed, createdAt)
    ReminderDto toDto(Reminder entity);

    List<ReminderDto> toDtoList(List<Reminder> entities);

    // --- Create/Update DTO to Entity ---
    @Mappings({
        @Mapping(target = "id", ignore = true),
        @Mapping(target = "user", ignore = true), // Set manually in service
        @Mapping(target = "completed", ignore = true), // Set default/handle separately
        @Mapping(target = "createdAt", ignore = true)
        // Fields mapping by name: message, dueDate
    })
    Reminder createDtoToEntity(ReminderCreateUpdateDto dto);

    @Mappings({
        @Mapping(target = "id", ignore = true),
        @Mapping(target = "user", ignore = true),
        @Mapping(target = "completed", ignore = true), // Handle completion separately
        @Mapping(target = "createdAt", ignore = true)
    })
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(ReminderCreateUpdateDto dto, @MappingTarget Reminder entity);

    // No mapping needed for ReminderSummaryDto as it's constructed directly in service
}
