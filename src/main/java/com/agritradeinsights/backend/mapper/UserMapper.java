package com.agritradeinsights.backend.mapper;

import com.agritradeinsights.backend.dto.users.UserCreateDto;
import com.agritradeinsights.backend.dto.users.UserDto;
import com.agritradeinsights.backend.dto.users.UserUpdateDto;
import com.agritradeinsights.backend.entity.Role; // Import Role
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import org.mapstruct.*; // Import more annotations
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection; // Import Collection
import java.util.List; // Import List
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mapper for User entity and its various DTOs.
 * Assumes camelCase fields in Java for Entity/DTOs.
 */
@Mapper(componentModel = "spring")
public interface UserMapper {

    // --- Entity to Response DTO ---
    @Mappings({
        // Jackson handles snake_case conversion for JSON keys like first_name, last_name etc.
        // Map Set<Role> to Set<String>
        @Mapping(source = "roles", target = "roles", qualifiedByName = "rolesToRoleNames")
        // Other fields (id, email, firstName, lastName, enabled, createdAt, updatedAt) map by name
    })
    UserDto toUserDto(User user);

    List<UserDto> toUserDtoList(List<User> users); // For lists

    // --- UserDetailsImpl to Response DTO ---
    @Mappings({
        // Jackson handles snake_case for keys like first_name, last_name
         @Mapping(source = "authorities", target = "roles", qualifiedByName = "authoritiesToRoleNames")
        // enabled, createdAt, updatedAt not directly available in UserDetailsImpl by default
        // Add @Mapping(target="enabled", constant="true") if needed, or get from service layer
    })
    UserDto userDetailsToUserDto(UserDetailsImpl userDetails);


    // --- Create DTO to Entity ---
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "password", ignore = true),
            @Mapping(target = "roles", ignore = true),
            @Mapping(target = "region", ignore = true), // <<< ADD THIS
            @Mapping(target = "createdAt", ignore = true),
            @Mapping(target = "updatedAt", ignore = true)
            // email, firstName, lastName, enabled map by name
    })
    User createDtoToEntity(UserCreateDto dto);


    // --- Update DTO to Existing Entity ---
    @Mappings({
            @Mapping(target = "id", ignore = true),
            @Mapping(target = "email", ignore = true),
            @Mapping(target = "password", ignore = true),
            @Mapping(target = "roles", ignore = true),
            @Mapping(target = "region", ignore = true), // <<< ADD THIS
            @Mapping(target = "createdAt", ignore = true),
            @Mapping(target = "updatedAt", ignore = true)
            // firstName, lastName, enabled map by name if present in DTO
    })
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEntityFromDto(UserUpdateDto dto, @MappingTarget User entity);


    // --- Helper methods for Role Mapping ---
    @Named("rolesToRoleNames")
    default Set<String> mapRoles(Set<Role> roles) {
        if (roles == null) {
            return null;
        }
        return roles.stream()
                    .map(role -> role.getName().name()) // Get ENUM name as String
                    .collect(Collectors.toSet());
    }

    @Named("authoritiesToRoleNames")
    default Set<String> mapAuthorities(Collection<? extends GrantedAuthority> authorities) {
        if (authorities == null) {
            return null;
        }
        return authorities.stream()
                          .map(GrantedAuthority::getAuthority)
                          .collect(Collectors.toSet());
    }
}
