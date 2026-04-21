package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.ChangePasswordDto;
import com.agritradeinsights.backend.dto.UserProfileUpdateDto;
import com.agritradeinsights.backend.dto.users.UserCreateDto;
import com.agritradeinsights.backend.dto.users.UserDto;
import com.agritradeinsights.backend.dto.users.UserFilterDto;
import com.agritradeinsights.backend.dto.users.UserUpdateDto;
import com.agritradeinsights.backend.entity.Role;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.enums.ERole; // Import ERole
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.exception.UniqueConstraintViolationException;
import com.agritradeinsights.backend.mapper.UserMapper;
import com.agritradeinsights.backend.repository.RoleRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import jakarta.persistence.criteria.*; // Import criteria package for Specification
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification; // Import Specification
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils; // Import StringUtils

import java.util.*;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserMapper userMapper;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private RefreshTokenService refreshTokenService; // To invalidate tokens

    @Override
    @Transactional(readOnly = true)
    public Page<UserDto> findAllFiltered(UserFilterDto filter, Pageable pageable) {
        log.debug("Fetching filtered users: filters={}, pageable={}", filter, pageable);

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Filter by Role Name
            if (StringUtils.hasText(filter.getRole())) {
                try {
                    // Assumes role name matches ERole enum names exactly
                    ERole roleEnum = ERole.valueOf(filter.getRole().toUpperCase());
                    // Join with roles table and check if the role name exists in the user's roles
                    Join<User, Role> userRoles = root.join("roles");
                    predicates.add(cb.equal(userRoles.get("name"), roleEnum));
                    // Prevent duplicates if user has multiple roles and other filters match
                    assert query != null;
                    query.distinct(true);
                } catch (IllegalArgumentException e) {
                    log.warn("Invalid role name provided for filtering: {}", filter.getRole());
                    // Optional: Add a predicate that matches nothing if role is invalid
                    // predicates.add(cb.disjunction()); // Always false
                }
            }

            // Filter by Enabled Status
            if (filter.getEnabled() != null) {
                predicates.add(cb.equal(root.get("enabled"), filter.getEnabled()));
            }

            // Filter by Search Term (Email, First Name, Last Name)
            if (StringUtils.hasText(filter.getSearch())) {
                String searchTerm = "%" + filter.getSearch().toLowerCase() + "%";
                Predicate searchPredicate = cb.or(
                        cb.like(cb.lower(root.get("email")), searchTerm),
                        cb.like(cb.lower(root.get("firstName")), searchTerm),
                        cb.like(cb.lower(root.get("lastName")), searchTerm)
                );
                predicates.add(searchPredicate);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<User> userPage = userRepository.findAll(spec, pageable);
        return userPage.map(userMapper::toUserDto); // Use mapper for conversion
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserDto> findById(Long id) {
        log.debug("Fetching user by ID: {}", id);
        return userRepository.findById(id).map(userMapper::toUserDto);
    }

    @Override
    public UserDto createUser(UserCreateDto createDto) {
        log.info("Admin creating new user with email: {}", createDto.getEmail());

        // 1. Check Email Uniqueness
        if (userRepository.existsByEmail(createDto.getEmail())) {
            throw new UniqueConstraintViolationException("User", "email", createDto.getEmail());
        }

        // 2. Map DTO to Entity (basic fields)
        User user = userMapper.createDtoToEntity(createDto);

        // 3. Hash Password
        user.setPassword(passwordEncoder.encode(createDto.getPassword()));

        // 4. Process Roles
        Set<Role> assignedRoles = processRoles(createDto.getRoles());
        user.setRoles(assignedRoles);

        // 5. Save User
        User savedUser = userRepository.save(user);
        log.info("User created successfully by admin with ID: {}", savedUser.getId());
        return userMapper.toUserDto(savedUser);
    }

    @Override
    public UserDto updateUser(Long id, UserUpdateDto updateDto) {
        log.info("Admin updating user with ID: {}", id);
        User existingUser = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        boolean needsTokenInvalidation = false;
        if (updateDto.getEnabled() != null && !updateDto.getEnabled() && existingUser.isEnabled()) {
            log.warn("User ID {} is being disabled by admin.", id);
            needsTokenInvalidation = true; // Mark for refresh token deletion AFTER saving changes
        }

        // 1. Update basic fields from DTO (using mapper ignores nulls)
        userMapper.updateEntityFromDto(updateDto, existingUser);

        // 2. Update Roles if provided
        if (updateDto.getRoles() != null && !updateDto.getRoles().isEmpty()) {
            Set<Role> assignedRoles = processRoles(updateDto.getRoles());
            existingUser.setRoles(assignedRoles); // Replace existing roles
        } else if (updateDto.getRoles() != null){
            // If an empty set is explicitly provided, maybe throw error or keep existing?
            // Let's assume it means keep existing - requires @NotEmpty on DTO if must have roles.
            log.warn("Empty role set provided for user update ID: {}. Roles not changed.", id);
        }

        // 3. Save User (before invalidating token)
        User updatedUser = userRepository.save(existingUser);

        // 4. Invalidate Refresh Token if user was disabled
        if (needsTokenInvalidation) {
            try {
                refreshTokenService.deleteByUserId(id);
                log.info("Refresh token invalidated for disabled user ID: {}", id);
            } catch (Exception e) {
                log.error("Failed to invalidate refresh token for disabled user ID {}: {}", id, e.getMessage());
                // Log error but don't fail the update operation itself
            }
        }

        log.info("User updated successfully by admin for ID: {}", updatedUser.getId());
        return userMapper.toUserDto(updatedUser);
    }

    @Override
    public void deleteUser(Long id) {
        log.warn("Admin request to delete/disable user with ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));

        if (!user.isEnabled()) {
            log.info("User ID {} is already disabled.", id);
            return; // Or proceed to hard delete if that's the desired logic for a second delete attempt
        }

        // Soft Delete: Disable the user
        user.setEnabled(false);
        userRepository.save(user);
        log.info("User ID {} disabled (soft delete).", id);

        // Invalidate Refresh Token
        try {
            refreshTokenService.deleteByUserId(id);
            log.info("Refresh token invalidated for deleted/disabled user ID: {}", id);
        } catch (Exception e) {
            log.error("Failed to invalidate refresh token for deleted/disabled user ID {}: {}", id, e.getMessage());
        }
        // Consider if hard delete is ever needed and how to handle dependencies (authored content etc.)
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto getCurrentUserProfile() {
        User currentUser = getCurrentUserEntity(); // Use helper
        return userMapper.toUserDto(currentUser);
    }

    @Override
    public UserDto updateCurrentUserProfile(UserProfileUpdateDto updateDto) {
        User currentUser = getCurrentUserEntity(); // Get current user entity
        log.info("Updating profile for user ID: {}", currentUser.getId());

        // Use a specific mapper method or apply updates manually/selectively
        // Manual update allows more control if needed
        boolean changed = false;
        if (updateDto.getFirstName() != null && !Objects.equals(currentUser.getFirstName(), updateDto.getFirstName())) {
            currentUser.setFirstName(updateDto.getFirstName());
            changed = true;
        }
        if (updateDto.getLastName() != null && !Objects.equals(currentUser.getLastName(), updateDto.getLastName())) {
            currentUser.setLastName(updateDto.getLastName());
            changed = true;
        }
        if (updateDto.getRegion() != null && !Objects.equals(currentUser.getRegion(), updateDto.getRegion())) {
            currentUser.setRegion(updateDto.getRegion());
            changed = true;
        }
        // Add other updatable fields here...
        // if (updateDto.getPhoneNumber() != null && !Objects.equals(currentUser.getPhoneNumber(), updateDto.getPhoneNumber())) {
        //     currentUser.setPhoneNumber(updateDto.getPhoneNumber());
        //     changed = true;
        // }

        User updatedUser = changed ? userRepository.save(currentUser) : currentUser;

        log.info("Profile updated successfully for user ID: {}", updatedUser.getId());
        return userMapper.toUserDto(updatedUser);
    }

    @Override
    public void changeCurrentUserPassword(ChangePasswordDto changePasswordDto) {
        User currentUser = getCurrentUserEntity();
        log.warn("User ID {} attempting password change.", currentUser.getId()); // Warn level for security event

        // 1. Verify Current Password
        if (!passwordEncoder.matches(changePasswordDto.getCurrentPassword(), currentUser.getPassword())) {
            log.error("Password change failed for user ID {}: Incorrect current password.", currentUser.getId());
            throw new BadCredentialsException("Incorrect current password provided.");
        }

        // 2. Check if new password is same as old
        if (passwordEncoder.matches(changePasswordDto.getNewPassword(), currentUser.getPassword())) {
            log.warn("User ID {} attempted to change password to the same password.", currentUser.getId());
            throw new IllegalArgumentException("New password cannot be the same as the old password.");
        }

        // 3. Encode and Set New Password
        currentUser.setPassword(passwordEncoder.encode(changePasswordDto.getNewPassword()));
        userRepository.save(currentUser);

        // 4. Security Measure: Invalidate existing refresh tokens upon password change
        try {
            refreshTokenService.deleteByUserId(currentUser.getId());
            log.info("Refresh token invalidated for user ID {} due to password change.", currentUser.getId());
        } catch (Exception e) {
            log.error("Failed to invalidate refresh token after password change for user ID {}: {}", currentUser.getId(), e.getMessage());
            // Log error but don't fail the password change itself
        }

        log.info("Password changed successfully for user ID: {}", currentUser.getId());
        // Optional: Send email notification about password change
        // emailService.sendSimpleMessage(currentUser.getEmail(), "Password Changed", "Your password was successfully changed.");
    }

    // --- Helper to get current User Entity ---
    private User getCurrentUserEntity() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new IllegalStateException("Cannot determine current authenticated user.");
        }
        Object principal = authentication.getPrincipal();
        Long userId;
        if (principal instanceof UserDetailsImpl) {
            userId = ((UserDetailsImpl) principal).getId();
        } else {
            // Handle other principal types if necessary, or throw error
            log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
            throw new IllegalStateException("Unexpected principal type in security context.");
        }

        // Fetch the full User entity
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id from security context", userId));
    }

    // Helper method to lookup Role entities from role name strings
    private Set<Role> processRoles(Set<String> roleNames) {
        Set<Role> roles = new HashSet<>();
        if (roleNames == null || roleNames.isEmpty()) {
            // Assign default role or throw error based on requirements
            log.warn("No roles provided, assigning default ROLE_USER."); // Example default
            Role defaultRole = roleRepository.findByName(ERole.ROLE_USER)
                    .orElseThrow(() -> new RuntimeException("Error: Default role ROLE_USER not found."));
            roles.add(defaultRole);
        } else {
            for (String roleName : roleNames) {
                try {
                    // Attempt to match string to ERole enum constant
                    ERole eRole = ERole.valueOf(roleName.toUpperCase());
                    Role role = roleRepository.findByName(eRole)
                            .orElseThrow(() -> new ResourceNotFoundException("Role", "name", roleName));
                    roles.add(role);
                } catch (IllegalArgumentException e) {
                    log.error("Invalid role name provided: {}", roleName);
                    // Throw exception or just ignore invalid roles based on requirements
                    throw new IllegalArgumentException("Invalid role specified: " + roleName);
                }
            }
        }
        return roles;
    }
}
