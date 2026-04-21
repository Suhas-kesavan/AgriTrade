// --- service/ReminderService.java (Interface) ---
package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.ReminderCreateUpdateDto;
import com.agritradeinsights.backend.dto.ReminderDto;
import com.agritradeinsights.backend.dto.ReminderSummaryDto;
import com.agritradeinsights.backend.entity.Reminder;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.mapper.ReminderMapper;
import com.agritradeinsights.backend.repository.ReminderRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import com.agritradeinsights.backend.security.services.UserDetailsImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Service interface for managing user-specific Reminders.
 */
public interface ReminderService {

    /**
     * Gets a summary of the current user's upcoming and overdue reminders.
     * @return ReminderSummaryDto containing counts.
     */
    ReminderSummaryDto getReminderSummaryForCurrentUser();

    /**
     * Finds all reminders for the currently authenticated user, paginated.
     * @param pageable Pagination and sorting information.
     * @return A Page of the user's ReminderDto entries.
     */
    Page<ReminderDto> findRemindersForCurrentUser(Pageable pageable);

    /**
     * Finds a specific reminder by ID, ensuring it belongs to the current user.
     * @param id The ID of the reminder.
     * @return Optional containing ReminderDto if found and owned by user.
     */
    Optional<ReminderDto> findReminderByIdForCurrentUser(Long id);

    /**
     * Creates a new reminder for the currently authenticated user.
     * @param createDto DTO containing data for the new reminder.
     * @return The created ReminderDto.
     */
    ReminderDto createReminder(ReminderCreateUpdateDto createDto);

    /**
     * Updates an existing reminder owned by the current user.
     * Does not update completion status via this method.
     * @param id The ID of the reminder to update.
     * @param updateDto DTO containing updated data (message, dueDate).
     * @return The updated ReminderDto.
     */
    ReminderDto updateReminder(Long id, ReminderCreateUpdateDto updateDto);

    /**
     * Marks a reminder owned by the current user as complete or incomplete.
     * @param id The ID of the reminder.
     * @param isCompleted The desired completion status.
     * @return The updated ReminderDto.
     */
    ReminderDto setReminderCompletionStatus(Long id, boolean isCompleted);


    /**
     * Deletes a reminder owned by the current user.
     * @param id The ID of the reminder to delete.
     */
    void deleteReminder(Long id);
}


// --- service/ReminderServiceImpl.java (Implementation) ---
