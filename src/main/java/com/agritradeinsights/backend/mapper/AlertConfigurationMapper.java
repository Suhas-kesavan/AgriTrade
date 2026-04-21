package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.AlertConfigurationCreateUpdateDto;
import com.agritradeinsights.backend.dto.AlertConfigurationDto;
import com.agritradeinsights.backend.entity.AlertConfiguration;
import com.agritradeinsights.backend.entity.Market; // Import Market
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper for AlertConfiguration entity and its DTOs.
 */
@Mapper(componentModel = "spring")
public interface AlertConfigurationMapper {

    // --- Entity to Response DTO ---
    @Mapping(source = "cropVariety.id", target = "cropVarietyId")
    @Mapping(source = "cropVariety.name", target = "cropVarietyName")
    @Mapping(source = "market.id", target = "marketId") // Handles null market
    @Mapping(source = "market.name", target = "marketName") // Handles null market
    // Other fields map by name: id, priceThreshold, condition, isActive, createdAt, updatedAt
    AlertConfigurationDto toDto(AlertConfiguration entity);

    List<AlertConfigurationDto> toDtoList(List<AlertConfiguration> entities);

    // --- Create/Update DTO to Entity ---
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "user", ignore = true),
            @Mapping(target = "cropVariety", ignore = true),
            @Mapping(target = "market", ignore = true),
            @Mapping(target = "createdAt", ignore = true),
            @Mapping(target = "updatedAt", ignore = true),
            @Mapping(target = "lastTriggeredAt", ignore = true) // <<< ADD THIS
            // priceThreshold, condition, isActive map by name
    })
    AlertConfiguration toEntity(AlertConfigurationCreateUpdateDto dto);

    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "user", ignore = true),
            @Mapping(target = "cropVariety", ignore = true),
            @Mapping(target = "market", ignore = true),
            @Mapping(target = "createdAt", ignore = true),
            @Mapping(target = "updatedAt", ignore = true),
            @Mapping(target = "lastTriggeredAt", ignore = true) // <<< ADD THIS
            // priceThreshold, condition, isActive map by name if present in DTO
    })
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(AlertConfigurationCreateUpdateDto dto, @MappingTarget AlertConfiguration entity);
}
