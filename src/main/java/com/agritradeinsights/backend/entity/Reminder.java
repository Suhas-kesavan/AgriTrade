package com.agritradeinsights.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.FutureOrPresent; // For dueDate validation
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate; // Using LocalDate for due date
import java.util.Objects;

@Entity
@Table(name = "reminders", indexes = {
    @Index(name = "idx_reminder_user_id", columnList = "user_id"),
    @Index(name = "idx_reminder_user_completed_due", columnList = "user_id, is_completed, due_date") // For summary queries
})
@Getter
@Setter
@NoArgsConstructor
public class Reminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // The user who owns this reminder

    @NotBlank(message = "Reminder message cannot be blank")
    @Size(max = 500, message = "Reminder message cannot exceed 500 characters")
    @Column(nullable = false, length = 500)
    private String message;

    @NotNull(message = "Due date must be provided")
    // @FutureOrPresent(message = "Due date must be today or in the future") // Optional: Enforce future dates only
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate; // Use LocalDate for just the date part

    @Column(name = "is_completed", nullable = false)
    private boolean completed = false; // Default to not completed

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // Optional: Add an updatedAt timestamp if needed
    // @UpdateTimestamp
    // @Column(name = "updated_at", nullable = false)
    // private Instant updatedAt;


    // --- equals() and hashCode() ---
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Reminder reminder = (Reminder) o;
        return id != null && Objects.equals(id, reminder.id);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : getClass().hashCode();
    }
}
