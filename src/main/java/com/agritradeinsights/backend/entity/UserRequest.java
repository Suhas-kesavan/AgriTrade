package com.agritradeinsights.backend.entity;

import com.agritradeinsights.backend.entity.enums.RequestPriority;
import com.agritradeinsights.backend.entity.enums.RequestStatus;
import com.agritradeinsights.backend.entity.enums.RequestType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "user_requests", indexes = {
    @Index(name = "idx_userrequest_user_id", columnList = "user_id"),
    @Index(name = "idx_userrequest_status", columnList = "status"),
    @Index(name = "idx_userrequest_type", columnList = "request_type")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // The user who submitted the request

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 30)
    private RequestType requestType;

    @NotBlank
    @Lob // For potentially long details
    @Column(nullable = false, columnDefinition = "TEXT")
    private String details;

    @CreationTimestamp
    @Column(name = "submitted_date", nullable = false, updatable = false)
    private Instant submittedDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 20) // Priority might be optional
    private RequestPriority priority;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RequestStatus status = RequestStatus.PENDING; // Default status

    @Lob // Admin notes can also be long
    @Column(name = "admin_notes", columnDefinition = "TEXT")
    private String adminNotes; // Notes added by admin/support staff

    // --- equals() and hashCode() ---
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserRequest that = (UserRequest) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : getClass().hashCode();
    }
}
