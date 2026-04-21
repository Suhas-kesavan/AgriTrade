package com.agritradeinsights.backend.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant; // Use Instant for timestamp

@Entity
@Table(name = "user_refresh_tokens")
@Getter
@Setter
@NoArgsConstructor
public class UserRefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Link to the User entity. CascadeType.ALL might be too aggressive,
    // PERSIST and MERGE are often safer. FetchType.LAZY is generally good.
    // OneToOne ensures one user has one token max (enforced by unique constraint on user_id)
    @OneToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "user_id", referencedColumnName = "id", nullable = false, unique = true)
    @NotNull
    private User user;

    @NotBlank
    @Column(nullable = false, unique = true, length = 100) // Ensure token value is unique and has adequate length
    private String token; // The secure random refresh token string

    @NotNull
    @Column(nullable = false)
    private Instant expiryDate; // The timestamp when this token expires

    public UserRefreshToken(User user, String token, Instant expiryDate) {
        this.user = user;
        this.token = token;
        this.expiryDate = expiryDate;
    }

    // Helper method to check expiry
    public boolean isExpired() {
        return Instant.now().isAfter(this.expiryDate);
    }
}
