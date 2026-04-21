package com.agritradeinsights.backend.service; // Or your package

import com.agritradeinsights.backend.entity.UserRefreshToken;

import java.util.Optional;

public interface RefreshTokenService {

    /**
     * Creates or updates a refresh token for the given user ID.
     * Deletes any existing token for the user before creating a new one.
     * @param userId The ID of the user.
     * @return The created UserRefreshToken entity.
     */
    UserRefreshToken createRefreshToken(Long userId);

    /**
     * Finds a refresh token by its token string.
     * @param token The token string.
     * @return Optional containing the token if found.
     */
    Optional<UserRefreshToken> findByToken(String token);

    /**
     * Verifies if the given refresh token has expired.
     * @param token The UserRefreshToken entity.
     * @return The token if it's valid (not expired).
     * @throws TokenRefreshException if the token is expired.
     */
    UserRefreshToken verifyExpiration(UserRefreshToken token);

    /**
     * Deletes the refresh token associated with the given user ID.
     * @param userId The ID of the user whose token should be deleted.
     * @return The number of tokens deleted (0 or 1).
     */
    int deleteByUserId(Long userId);
}
