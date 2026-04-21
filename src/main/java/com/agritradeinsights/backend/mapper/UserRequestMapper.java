package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.AdminUserRequestDto; // Import Admin DTO
import com.agritradeinsights.backend.dto.AdminUserRequestUpdateDto; // Import Admin Update DTO
import com.agritradeinsights.backend.dto.UserRequestCreateDto;
import com.agritradeinsights.backend.dto.UserRequestDto;
import com.agritradeinsights.backend.entity.User; // Import User
import com.agritradeinsights.backend.entity.UserRequest;
import org.mapstruct.*; // Import necessary annotations

import java.util.List;

/**
 * Mapper for UserRequest entity and its DTOs (User and Admin views).
 */
@Mapper(componentModel = "spring")
public interface UserRequestMapper {

    // --- Entity to User Response DTO (Existing) ---
    UserRequestDto toDto(UserRequest entity);
    List<UserRequestDto> toDtoList(List<UserRequest> entities);

    // --- Create DTO to Entity (Existing) ---
    @Mappings({ /* ... existing ignore mappings ... */ })
    UserRequest createDtoToEntity(UserRequestCreateDto dto);

    // --- NEW: Entity to Admin Response DTO ---
    @Mappings({
            @Mapping(source = "user.id", target = "userId"),
            @Mapping(source = "user.email", target = "userEmail"),
            @Mapping(source = "user.firstName", target = "userFirstName"),
            @Mapping(source = "user.lastName", target = "userLastName")
            // Other fields (id, requestType, details, submittedDate, priority, status, adminNotes) map by name
    })
    AdminUserRequestDto toAdminDto(UserRequest entity);

    List<AdminUserRequestDto> toAdminDtoList(List<UserRequest> entities);

    // --- NEW: Admin Update DTO to Existing Entity ---
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "user", ignore = true),
            @Mapping(target = "requestType", ignore = true), // Don't update type
            @Mapping(target = "details", ignore = true), // Don't update details
            @Mapping(target = "submittedDate", ignore = true)
            // Fields mapping by name if present in DTO: status, priority, adminNotes
    })
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromAdminDto(AdminUserRequestUpdateDto dto, @MappingTarget UserRequest entity);
}
