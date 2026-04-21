package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.crops.CropCreateRequest;
import com.agritradeinsights.backend.dto.crops.CropDto;
import com.agritradeinsights.backend.entity.Crop;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings; // Import Mappings

import java.util.List;


// Keep 'uses = CropVarietyMapper.class' if CropDto includes varieties
@Mapper(componentModel = "spring", uses = CropVarietyMapper.class)
public interface CropMapper {

    // Map from Crop Entity (camelCase) to CropDto (camelCase)
    // Jackson handles snake_case JSON
    // 'imageUrl' should map automatically by name if DTO field is also 'imageUrl'
    CropDto toDto(Crop entity);

    // Map from CropCreateRequest DTO (camelCase) to Crop Entity (camelCase)
    // Jackson handles snake_case JSON for incoming request
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "varieties", ignore = true) // Varieties managed separately
            // 'name', 'description', 'category', 'imageUrl' should map automatically by name
    })
    Crop toEntity(CropCreateRequest dto);

    List<CropDto> toDtoList(List<Crop> entities);
}
