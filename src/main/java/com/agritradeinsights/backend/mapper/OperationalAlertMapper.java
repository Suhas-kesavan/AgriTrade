package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.OperationalAlertCreateDto;
import com.agritradeinsights.backend.dto.OperationalAlertDto;
import com.agritradeinsights.backend.dto.OperationalAlertUpdateDto;
import com.agritradeinsights.backend.entity.OperationalAlert;
import com.agritradeinsights.backend.entity.User;
import org.mapstruct.*;

import java.util.List;

@Mapper(componentModel = "spring")
public interface OperationalAlertMapper {

    @Mapping(source = "issuedBy", target = "issuedByName", qualifiedByName = "userToFullName")
    OperationalAlertDto toDto(OperationalAlert entity);

    List<OperationalAlertDto> toDtoList(List<OperationalAlert> entities);

    @Mappings({
        @Mapping(target = "id", ignore = true),
        @Mapping(target = "issuedBy", ignore = true), // Set in service
        @Mapping(target = "createdAt", ignore = true),
        @Mapping(target = "updatedAt", ignore = true)
        // status might be defaulted in DTO or set in service
    })
    OperationalAlert createDtoToEntity(OperationalAlertCreateDto dto);

    @Mappings({
        @Mapping(target = "id", ignore = true),
        @Mapping(target = "issuedBy", ignore = true), // Issuer doesn't change
        @Mapping(target = "createdAt", ignore = true),
        @Mapping(target = "updatedAt", ignore = true)
    })
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE,
                 nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS) // Ensure nulls in DTO clear fields
    void updateEntityFromDto(OperationalAlertUpdateDto dto, @MappingTarget OperationalAlert entity);

    // Helper to map User to full name string
    @Named("userToFullName")
    default String userToFullName(User user) {
        if (user == null) return null;
        String firstName = user.getFirstName() != null ? user.getFirstName() : "";
        String lastName = user.getLastName() != null ? user.getLastName() : "";
        String fullName = (firstName + " " + lastName).trim();
        return fullName.isEmpty() ? user.getEmail() : fullName; // Fallback to email
    }
}
