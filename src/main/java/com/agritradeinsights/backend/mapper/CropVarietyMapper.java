package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.CropVarietyInfo;
import com.agritradeinsights.backend.dto.crops.CropVarietyDto;
import com.agritradeinsights.backend.entity.CropVariety;
// Import CropVarietyCreateRequest if you define it
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring") // Makes it a Spring bean
public interface CropVarietyMapper {

    @Mapping(source = "crop.id", target = "cropId") // Map Crop object's ID to cropId field
    CropVarietyDto toDto(CropVariety entity);

    // Mapping from Create Request DTO to Entity (Example - assumes CropVarietyCreateRequest exists)
    // @Mapping(target = "id", ignore = true) // Ignore ID during creation
    // @Mapping(target = "crop", ignore = true) // Ignore Crop object, set manually in service
    // CropVariety toEntity(CropVarietyCreateRequest dto);

    List<CropVarietyDto> toDtoList(List<CropVariety> entities);
    CropVarietyInfo toCropVarietyInfo(CropVariety entity);
    List<CropVarietyInfo> toCropVarietyInfoList(List<CropVariety> entities);

    CropVariety toEntity(CropVarietyDto cropVarietyDto);
}
