package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.users.UnitDto;
import com.agritradeinsights.backend.entity.Unit;
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper for Unit entity and UnitDto.
 */
@Mapper(componentModel = "spring")
public interface UnitMapper {

    // Entity (camelCase) to DTO (camelCase)
    UnitDto toDto(Unit unit);

    List<UnitDto> toDtoList(List<Unit> units);

    // DTO (camelCase) to Entity (camelCase) for Creation
    @Mapping(target = "id", ignore = true) // Ignore ID on creation
    Unit toEntity(UnitDto unitDto);

    // Update existing Entity from DTO
    @Mapping(target = "id", ignore = true) // Don't update ID
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(UnitDto unitDto, @MappingTarget Unit unit);
}
