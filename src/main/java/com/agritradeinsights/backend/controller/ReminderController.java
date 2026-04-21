package com.agritradeinsights.backend.controller;

import com.agritradeinsights.backend.dto.ReminderCreateUpdateDto;
import com.agritradeinsights.backend.dto.ReminderDto;
import com.agritradeinsights.backend.dto.ReminderSummaryDto;
import com.agritradeinsights.backend.service.ReminderService;
import com.google.common.base.CaseFormat; // Import Guava CaseFormat
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest; // Import PageRequest
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List; // Import List
import java.util.stream.Collectors; // Import Collectors

/**
 * REST Controller for authenticated users to manage their Reminders.
 * Includes manual mapping for snake_case sort parameters.
 */
@RestController
@RequestMapping("/api/reminders") // Base path for reminders
@PreAuthorize("isAuthenticated()") // All endpoints require authentication
public class ReminderController {

    private static final Logger log = LoggerFactory.getLogger(ReminderController.class);

    @Autowired
    private ReminderService reminderService;

    /**
     * Gets a summary of the current user's upcoming and overdue reminders.
     * @return ReminderSummaryDto.
     */
    @GetMapping("/mine/summary")
    public ResponseEntity<ReminderSummaryDto> getMyReminderSummary() {
        log.info("Request received for current user's reminder summary");
        ReminderSummaryDto summary = reminderService.getReminderSummaryForCurrentUser();
        return ResponseEntity.ok(summary);
    }

    /**
     * Gets the current user's reminders, paginated.
     * Maps snake_case sort parameters (e.g., ?sort=due_date,asc).
     * @param pageable Pagination/sorting info.
     * @return Page of ReminderDto.
     */
    @GetMapping("/mine")
    public ResponseEntity<Page<ReminderDto>> getMyReminders(
            // Default sort uses Java camelCase field name
            @PageableDefault(size = 10, sort = "dueDate", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        log.info("Request received for current user's reminders (Raw Pageable): {}", pageable);
        // --- Map Sort Properties ---
        Pageable mappedPageable = mapSortPropertiesToCamelCase(pageable);
        log.info("Mapped Pageable for Service: {}", mappedPageable);
        // --- End Mapping ---

        Page<ReminderDto> reminderPage = reminderService.findRemindersForCurrentUser(mappedPageable); // Use mapped Pageable
        return ResponseEntity.ok(reminderPage);
    }

    /**
     * Gets a specific reminder by ID, ensuring it belongs to the current user.
     * @param id The ID of the reminder.
     * @return The ReminderDto or 404 Not Found.
     */
    @GetMapping("/mine/{id}")
    public ResponseEntity<ReminderDto> getMyReminderById(@PathVariable Long id) {
        // ... (no changes needed) ...
        log.info("Request received for user's own reminder ID: {}", id);
        return reminderService.findReminderByIdForCurrentUser(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Creates a new reminder for the current user.
     * @param createDto DTO with reminder details (JSON expected in snake_case).
     * @return The created ReminderDto (JSON returned in snake_case).
     */
    @PostMapping
    public ResponseEntity<ReminderDto> createReminder(
            @Valid @RequestBody ReminderCreateUpdateDto createDto
    ) {
        // ... (no changes needed) ...
        log.info("Request received to create reminder: {}", createDto.getMessage());
        ReminderDto createdReminder = reminderService.createReminder(createDto);
        return new ResponseEntity<>(createdReminder, HttpStatus.CREATED);
    }

    /**
     * Updates an existing reminder (message, due date) belonging to the current user.
     * @param id The ID of the reminder to update.
     * @param updateDto DTO with updated details (JSON expected in snake_case).
     * @return The updated ReminderDto (JSON returned in snake_case).
     */
    @PutMapping("/{id}")
    public ResponseEntity<ReminderDto> updateReminder(
            @PathVariable Long id,
            @Valid @RequestBody ReminderCreateUpdateDto updateDto
    ) {
        // ... (no changes needed) ...
        log.info("Request received to update reminder ID: {}", id);
        ReminderDto updatedReminder = reminderService.updateReminder(id, updateDto);
        return ResponseEntity.ok(updatedReminder);
    }

    /**
     * Marks a reminder as complete or incomplete.
     * @param id The ID of the reminder.
     * @param completed The desired completion status (true or false).
     * @return The updated ReminderDto.
     */
    @PatchMapping("/{id}/completion")
    public ResponseEntity<ReminderDto> setReminderCompletion(
            @PathVariable Long id,
            @RequestParam(name = "is_completed") boolean completed // Expect snake_case param
    ) {
        // ... (no changes needed) ...
        log.info("Request received to set completion status to {} for reminder ID: {}", completed, id);
        ReminderDto updatedReminder = reminderService.setReminderCompletionStatus(id, completed);
        return ResponseEntity.ok(updatedReminder);
    }


    /**
     * Deletes a reminder belonging to the current user.
     * @param id The ID of the reminder to delete.
     * @return 204 No Content on success.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReminder(@PathVariable Long id) {
        // ... (no changes needed) ...
        log.info("Request received to delete reminder ID: {}", id);
        reminderService.deleteReminder(id);
        return ResponseEntity.noContent().build();
    }

    // --- Helper Method for Sort Mapping (Conditional Conversion) ---
    private Pageable mapSortPropertiesToCamelCase(Pageable pageable) {
        Sort originalSort = pageable.getSort();
        if (originalSort.isUnsorted()) {
            return pageable; // No sorting requested
        }

        List<Sort.Order> mappedOrders = originalSort.stream()
                .map(order -> {
                    String property = order.getProperty();
                    String mappedProperty = property; // Default to original

                    // Only convert if the property contains an underscore (likely snake_case)
                    if (property.contains("_")) {
                        try {
                            // Convert snake_case to camelCase
                            mappedProperty = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.LOWER_CAMEL, property);
                            log.trace("Mapping sort property '{}' to '{}'", property, mappedProperty);
                        } catch (Exception e) {
                            log.warn("Could not convert sort property '{}' from snake_case to camelCase: {}", property, e.getMessage());
                            mappedProperty = property; // Fallback to original on error
                        }
                    } else {
                        // Assume property is already camelCase (e.g., from @PageableDefault)
                        log.trace("Sort property '{}' assumed to be camelCase, no mapping applied.", property);
                    }
                    // Return new Order object with potentially mapped property name
                    return order.isAscending() ? Sort.Order.asc(mappedProperty) : Sort.Order.desc(mappedProperty);
                })
                .collect(Collectors.toList());

        Sort mappedSort = Sort.by(mappedOrders);

        // Create new PageRequest with original page/size but mapped sort
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), mappedSort);
    }

}
