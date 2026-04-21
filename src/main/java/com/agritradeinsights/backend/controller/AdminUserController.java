package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.users.UserCreateDto;
import com.agritradeinsights.backend.dto.users.UserDto;
import com.agritradeinsights.backend.dto.users.UserFilterDto;
import com.agritradeinsights.backend.dto.users.UserUpdateDto;
import com.agritradeinsights.backend.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for Admin operations on User entities.
 */
@RestController
@RequestMapping("/api/admin/users") // Specific path for admin user management
@PreAuthorize("hasRole('ADMIN')")   // Secure all endpoints for Admin
public class AdminUserController {

    private static final Logger log = LoggerFactory.getLogger(AdminUserController.class);

    @Autowired
    private UserService userService;

    /**
     * Gets a paginated and filtered list of users. Admin only.
     * Filters: role, enabled, search (for email/name)
     * Sorting: e.g., sort=email,asc or sort=created_at,desc
     */
    @GetMapping
    public ResponseEntity<Page<UserDto>> getUsersFiltered(
            @RequestParam(name = "role", required = false) String role,
            @RequestParam(name = "enabled", required = false) Boolean enabled,
            @RequestParam(name = "search", required = false) String search,
            @PageableDefault(size = 20, sort = "email", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        log.info("Admin request: Get users filtered - Role='{}', Enabled={}, Search='{}', Page={}",
                 role, enabled, search, pageable);

        UserFilterDto filter = new UserFilterDto();
        filter.setRole(role);
        filter.setEnabled(enabled);
        filter.setSearch(search);

        Page<UserDto> userPage = userService.findAllFiltered(filter, pageable);
        return ResponseEntity.ok(userPage);
    }

    /**
     * Gets a single user by ID. Admin only.
     */
    @GetMapping("/{id}")
    public ResponseEntity<UserDto> getUserById(@PathVariable Long id) {
        log.info("Admin request: Get user by ID - {}", id);
        return userService.findById(id)
                          .map(ResponseEntity::ok)
                          .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Creates a new user. Admin only.
     */
    @PostMapping
    public ResponseEntity<UserDto> createUser(@Valid @RequestBody UserCreateDto createDto) {
        log.info("Admin request: Create user - {}", createDto.getEmail());
        UserDto createdUser = userService.createUser(createDto);
        return new ResponseEntity<>(createdUser, HttpStatus.CREATED);
    }

    /**
     * Updates an existing user. Admin only. Excludes password update.
     */
    @PutMapping("/{id}")
    public ResponseEntity<UserDto> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateDto updateDto
    ) {
        log.info("Admin request: Update user - ID={}", id);
        UserDto updatedUser = userService.updateUser(id, updateDto);
        return ResponseEntity.ok(updatedUser);
    }

    /**
     * Deletes (soft delete - disables) a user. Admin only.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        log.warn("Admin request: Delete (disable) user - ID={}", id); // Warn for delete
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
