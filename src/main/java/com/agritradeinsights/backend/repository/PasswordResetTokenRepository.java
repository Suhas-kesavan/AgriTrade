package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.PasswordResetToken;
import com.agritradeinsights.backend.entity.User; // Import User
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying; // Import Modifying
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional; // Import Transactional


import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    /**
     * Finds a password reset token by its unique token string.
     * @param token The token string.
     * @return Optional containing the token if found.
     */
    Optional<PasswordResetToken> findByToken(String token);

    /**
     * Deletes all tokens associated with a specific user.
     * Useful when a user successfully resets password or requests a new token.
     * @param user The User entity.
     * @return The number of tokens deleted.
     */
    @Modifying // Required for delete queries
    @Transactional // Required for modifying queries outside default transactional context
    int deleteByUser(User user);
}
