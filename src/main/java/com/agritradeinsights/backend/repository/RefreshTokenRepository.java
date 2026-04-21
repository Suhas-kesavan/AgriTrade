package com.agritradeinsights.backend.repository;

import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.UserRefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional; // Needed for modifying queries potentially

import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<UserRefreshToken, Long> {

    /**
     * Finds a refresh token by its token string.
     * @param token The refresh token string.
     * @return Optional containing the UserRefreshToken if found.
     */
    Optional<UserRefreshToken> findByToken(String token);

    /**
     * Finds the refresh token associated with a specific user.
     * Since it's OneToOne, this should return at most one.
     * @param user The User entity.
     * @return Optional containing the UserRefreshToken if found.
     */
    Optional<UserRefreshToken> findByUser(User user);

    /**
     * Deletes the refresh token associated with a specific user.
     * Useful for logout or when issuing a new token to replace an old one.
     * The @Modifying annotation is needed for non-select queries.
     * Transactional might be needed if called outside a transactional service method.
     * @param user The User entity whose token should be deleted.
     * @return The number of tokens deleted (should be 0 or 1 for OneToOne).
     */
    @Modifying
    @Transactional // Add Transactional here or ensure calling service method is Transactional
    int deleteByUser(User user);

    // Optional: Delete by user ID if more convenient sometimes
    // @Modifying
    // @Transactional
    // int deleteByUserId(Long userId);
}
