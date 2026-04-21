package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.ForecastDto;
import com.agritradeinsights.backend.entity.Forecast;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ForecastMapper {

    @Mapping(source = "cropVariety.id", target = "cropVarietyId")
    @Mapping(source = "cropVariety.name", target = "cropVarietyName")
    ForecastDto toDto(Forecast entity);

    // Usually, Forecast entities are created by the forecasting engine,
    // so a direct mapping from a request DTO might not be needed.
    // If needed, add a mapping like:
    // @Mapping(target = "id", ignore = true)
    // @Mapping(target = "cropVariety", ignore = true) // Set manually
    // @Mapping(target = "createdAt", ignore = true) // Set automatically
    // Forecast toEntity(ForecastCreateRequest dto);

    List<ForecastDto> toDtoList(List<Forecast> entities);
}
