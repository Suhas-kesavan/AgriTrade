package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.Reminder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface ReminderRepository extends JpaRepository<Reminder, Long>, JpaSpecificationExecutor<Reminder> {

    /**
     * Finds all reminders for a specific user, paginated.
     */
    Page<Reminder> findByUserId(Long userId, Pageable pageable);

    /**
     * Finds a specific reminder by its ID, ensuring it belongs to the specified user.
     */
    Optional<Reminder> findByIdAndUserId(Long id, Long userId);

    /**
     * Checks if a reminder exists for a given ID and user ID.
     */
    boolean existsByIdAndUserId(Long id, Long userId);

    /**
     * Counts incomplete reminders for a user due within a specific date range (e.g., upcoming week).
     * @param userId The user's ID.
     * @param completed The completion status (false).
     * @param startDate Start date of the range (inclusive).
     * @param endDate End date of the range (inclusive).
     * @return Count of upcoming reminders.
     */
    long countByUserIdAndCompletedAndDueDateBetween(Long userId, boolean completed, LocalDate startDate, LocalDate endDate);

    /**
     * Counts incomplete reminders for a user due before a specific date (overdue).
     * @param userId The user's ID.
     * @param completed The completion status (false).
     * @param date The date to compare against (typically today).
     * @return Count of overdue reminders.
     */
    long countByUserIdAndCompletedAndDueDateBefore(Long userId, boolean completed, LocalDate date);

}
