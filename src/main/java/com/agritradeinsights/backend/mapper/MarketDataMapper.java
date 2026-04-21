package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.LocalPriceDto;
import com.agritradeinsights.backend.dto.market.MarketDataCreateDto;
import com.agritradeinsights.backend.dto.market.MarketDataDto;
import com.agritradeinsights.backend.dto.market.MarketDataUpdateDto; // Import Update DTO
import com.agritradeinsights.backend.entity.MarketData;
import org.mapstruct.*; // Import more annotations if needed

import java.util.List;

/**
 * Mapper for MarketData entity and its DTOs.
 * Assumes Entity/DTOs use Java camelCase fields. Jackson handles JSON snake_case.
 */
@Mapper(componentModel = "spring")
public interface MarketDataMapper {

    // --- Entity to Response DTO ---
    @Mappings({
            @Mapping(source = "cropVariety.id", target = "cropVarietyId"),
            @Mapping(source = "cropVariety.name", target = "cropVarietyName"),
            @Mapping(source = "market.id", target = "marketId"),
            @Mapping(source = "market.name", target = "marketName"),
            @Mapping(source = "unit.id", target = "unitId"), // Handles null unit gracefully
            @Mapping(source = "unit.name", target = "unitName") // Handles null unit gracefully
            // Other fields (id, date, dataType, volume, price, source, createdAt) map by name
    })
    MarketDataDto toDto(MarketData entity);

    List<MarketDataDto> toDtoList(List<MarketData> entities);

    // --- Create DTO to Entity ---
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "cropVariety", ignore = true), // Set in service
            @Mapping(target = "market", ignore = true),      // Set in service
            @Mapping(target = "unit", ignore = true),        // Set in service
            @Mapping(target = "createdAt", ignore = true)
            // Other fields (date, dataType, volume, price, source) map by name
    })
    MarketData createDtoToEntity(MarketDataCreateDto dto);

    // --- Update DTO to Existing Entity ---
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "cropVariety", ignore = true), // Handle relationship updates in service
            @Mapping(target = "market", ignore = true),      // Handle relationship updates in service
            @Mapping(target = "unit", ignore = true),        // Handle relationship updates in service
            @Mapping(target = "createdAt", ignore = true)    // Never update createdAt
    })
    // Ignore null fields from DTO, allowing partial updates
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(MarketDataUpdateDto dto, @MappingTarget MarketData entity);


    @Mappings({
            @Mapping(source = "cropVariety.name", target = "cropVarietyName"),
            @Mapping(source = "market.name", target = "marketName"),
            @Mapping(source = "unit.name", target = "unitName"), // Handles null unit
            // date and price map by name
    })
    LocalPriceDto toLocalPriceDto(MarketData entity);

    // Optional: List version if needed, though often mapping happens in service stream
    List<LocalPriceDto> toLocalPriceDtoList(List<MarketData> entities);

}
