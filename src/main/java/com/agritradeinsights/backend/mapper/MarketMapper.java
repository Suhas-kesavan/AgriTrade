package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.MarketInfo;
import com.agritradeinsights.backend.dto.market.MarketDto;
import com.agritradeinsights.backend.entity.Market;
import org.mapstruct.*;

import java.util.List;

/**
 * Mapper for Market entity and MarketDto.
 */
@Mapper(componentModel = "spring")
public interface MarketMapper {

    // Entity (camelCase) to DTO (camelCase)
    MarketDto toDto(Market market);

    List<MarketDto> toDtoList(List<Market> markets);

    // DTO (camelCase) to Entity (camelCase) for Creation
    @Mapping(target = "id", ignore = true) // Ignore ID on creation
    Market toEntity(MarketDto marketDto);

    // Update existing Entity from DTO
    @Mapping(target = "id", ignore = true) // Don't update ID
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(MarketDto marketDto, @MappingTarget Market market);


    MarketInfo toMarketInfo(Market market);
    List<MarketInfo> toMarketInfoList(List<Market> markets);



}
