package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.SettingDto;
import com.agritradeinsights.backend.dto.SettingUpdateDto;
import com.agritradeinsights.backend.entity.Setting;
import org.mapstruct.*; // Import necessary annotations

import java.util.List;

/**
 * Mapper for Setting entity and DTOs. Handles 'editable' field.
 */
@Mapper(componentModel = "spring")
public interface SettingMapper {

    // Entity to DTO
    // Fields map by name (settingKey, settingValue, description, editable, updatedAt)
    SettingDto toDto(Setting setting);

    List<SettingDto> toDtoList(List<Setting> settings);

    // DTO to Entity (for potential Create operation using SettingDto)
    @Mappings({
            @Mapping(target = "updatedAt", ignore = true), // Set automatically
            // All other fields (settingKey, settingValue, description, editable) map by name
    })
    Setting createDtoToEntity(SettingDto dto); // Map from full DTO if used for create

    // Update Entity from Update DTO
    @Mappings({
            @Mapping(target = "settingKey", ignore = true),
            @Mapping(target = "description", ignore = true),
            @Mapping(target = "editable", ignore = true), // Don't update editable flag via this DTO
            @Mapping(target = "updatedAt", ignore = true)
    })
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateSettingFromDto(SettingUpdateDto dto, @MappingTarget Setting setting);

    // Optional: Update Entity from full SettingDto (if needed, e.g., admin can change description/editable)
    @Mappings({
            @Mapping(target = "settingKey", ignore = true), // Don't update key
            @Mapping(target = "updatedAt", ignore = true)
            // Maps settingValue, description, editable
    })
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateSettingFromFullDto(SettingDto dto, @MappingTarget Setting setting);

}
