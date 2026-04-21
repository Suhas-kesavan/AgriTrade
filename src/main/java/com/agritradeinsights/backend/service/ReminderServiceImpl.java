package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.dto.ReminderCreateUpdateDto;
import com.agritradeinsights.backend.dto.ReminderDto;
import com.agritradeinsights.backend.dto.ReminderSummaryDto;
import com.agritradeinsights.backend.entity.Reminder;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

@Service
@Transactional
public class ReminderServiceImpl implements ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderServiceImpl.class);
    private static final int UPCOMING_DAYS = 7; // Define "upcoming" as next 7 days

    @Autowired
    private ReminderRepository reminderRepository;
    @Autowired private ReminderMapper reminderMapper;
    @Autowired private UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public ReminderSummaryDto getReminderSummaryForCurrentUser() {
        Long currentUserId = getCurrentUserId();
        log.debug("Fetching reminder summary for user ID: {}", currentUserId);

        LocalDate today = LocalDate.now();
        LocalDate upcomingEndDate = today.plusDays(UPCOMING_DAYS);

        long overdueCount = reminderRepository.countByUserIdAndCompletedAndDueDateBefore(currentUserId, false, today);
        // Upcoming includes today up to N days ahead
        long upcomingCount = reminderRepository.countByUserIdAndCompletedAndDueDateBetween(currentUserId, false, today, upcomingEndDate);

        return new ReminderSummaryDto(upcomingCount, overdueCount);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReminderDto> findRemindersForCurrentUser(Pageable pageable) {
        Long currentUserId = getCurrentUserId();
        log.debug("Fetching reminders for user ID {}, pageable: {}", currentUserId, pageable);
        Page<Reminder> reminderPage = reminderRepository.findByUserId(currentUserId, pageable);
        return reminderPage.map(reminderMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReminderDto> findReminderByIdForCurrentUser(Long id) {
        Long currentUserId = getCurrentUserId();
        log.debug("Fetching reminder ID {} for user ID {}", id, currentUserId);
        return reminderRepository.findByIdAndUserId(id, currentUserId)
                                 .map(reminderMapper::toDto);
    }

    @Override
    public ReminderDto createReminder(ReminderCreateUpdateDto createDto) {
        Long currentUserId = getCurrentUserId();
        log.info("User ID {} creating reminder", currentUserId);
        User currentUser = userRepository.getReferenceById(currentUserId);

        Reminder reminder = reminderMapper.createDtoToEntity(createDto);
        reminder.setUser(currentUser);
        reminder.setCompleted(false); // Ensure new reminders are not complete

        Reminder savedReminder = reminderRepository.save(reminder);
        log.info("Reminder created successfully with ID {} for user ID {}", savedReminder.getId(), currentUserId);
        return reminderMapper.toDto(savedReminder);
    }

    @Override
    public ReminderDto updateReminder(Long id, ReminderCreateUpdateDto updateDto) {
        Long currentUserId = getCurrentUserId();
        log.info("User ID {} updating reminder ID {}", currentUserId, id);

        Reminder existingReminder = reminderRepository.findByIdAndUserId(id, currentUserId)
             .orElseThrow(() -> new ResourceNotFoundException("Reminder", "id (owned by user " + currentUserId + ")", id));

        // Use mapper to update message and dueDate, ignoring nulls from DTO
        reminderMapper.updateEntityFromDto(updateDto, existingReminder);

        Reminder updatedReminder = reminderRepository.save(existingReminder);
        log.info("Reminder ID {} updated successfully for user ID {}", updatedReminder.getId(), currentUserId);
        return reminderMapper.toDto(updatedReminder);
    }

     @Override
     public ReminderDto setReminderCompletionStatus(Long id, boolean isCompleted) {
         Long currentUserId = getCurrentUserId();
         log.info("User ID {} setting completion status to {} for reminder ID {}", currentUserId, isCompleted, id);

         Reminder existingReminder = reminderRepository.findByIdAndUserId(id, currentUserId)
              .orElseThrow(() -> new ResourceNotFoundException("Reminder", "id (owned by user " + currentUserId + ")", id));

         existingReminder.setCompleted(isCompleted);
         Reminder updatedReminder = reminderRepository.save(existingReminder);
         log.info("Reminder ID {} completion status set to {} for user ID {}", updatedReminder.getId(), isCompleted, currentUserId);
         return reminderMapper.toDto(updatedReminder);
     }


    @Override
    public void deleteReminder(Long id) {
        Long currentUserId = getCurrentUserId();
        log.warn("User ID {} deleting reminder ID {}", currentUserId, id);

        if (!reminderRepository.existsByIdAndUserId(id, currentUserId)) {
            throw new ResourceNotFoundException("Reminder", "id (owned by user " + currentUserId + ")", id);
        }
        reminderRepository.deleteById(id);
        log.info("Reminder ID {} deleted successfully for user ID {}", id, currentUserId);
    }

    // Helper to get current user ID (same as used in other services)
    private Long getCurrentUserId() {
        // ... (implementation remains the same) ...
         Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
         if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
             throw new IllegalStateException("Cannot determine current authenticated user.");
         }
         Object principal = authentication.getPrincipal();
         if (principal instanceof UserDetailsImpl) {
             return ((UserDetailsImpl) principal).getId();
         } else {
             log.error("Security Principal is not an instance of UserDetailsImpl: {}", principal.getClass().getName());
             throw new IllegalStateException("Unexpected principal type in security context.");
         }
    }
}
