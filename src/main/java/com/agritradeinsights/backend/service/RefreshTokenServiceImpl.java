package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.entity.UserRefreshToken;
import com.agritradeinsights.backend.exception.ResourceNotFoundException;
import com.agritradeinsights.backend.exception.TokenRefreshException;
import com.agritradeinsights.backend.repository.RefreshTokenRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import org.slf4j.Logger; // Import Logger
import org.slf4j.LoggerFactory; // Import LoggerFactory
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenServiceImpl.class); // Added logger

    @Value("${jwt.refresh.duration.ms}")
    private Long refreshTokenDurationMs;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Override
    public Optional<UserRefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }

    @Override
    @Transactional // Ensure atomicity
    public UserRefreshToken createRefreshToken(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(
                () -> {
                    // Log the error before throwing
                    log.error("User not found with ID: {} during refresh token creation.", userId);
                    return new ResourceNotFoundException("User", "id", userId);
                });

        // Try to find an existing token for this user
        Optional<UserRefreshToken> existingTokenOpt = refreshTokenRepository.findByUser(user);

        UserRefreshToken refreshToken;
        if (existingTokenOpt.isPresent()) {
            // If token exists, update its fields
            log.debug("Existing refresh token found for user ID: {}. Updating it.", userId);
            refreshToken = existingTokenOpt.get();
            refreshToken.setToken(UUID.randomUUID().toString()); // Generate a new token string
            refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        } else {
            // If no token exists, create a new one
            log.debug("No existing refresh token found for user ID: {}. Creating a new one.", userId);
            refreshToken = new UserRefreshToken();
            refreshToken.setUser(user);
            refreshToken.setToken(UUID.randomUUID().toString());
            refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        }

        // Save the new or updated token
        UserRefreshToken savedToken = refreshTokenRepository.save(refreshToken);
        log.info("Refresh token created/updated successfully for user ID: {}", userId);
        return savedToken;
    }

    @Override
    public UserRefreshToken verifyExpiration(UserRefreshToken token) {
        if (token.getExpiryDate().compareTo(Instant.now()) < 0) {
            log.warn("Refresh token ID: {} for user ID: {} has expired. Deleting token.", token.getId(), token.getUser().getId());
            refreshTokenRepository.delete(token);
            throw new TokenRefreshException(token.getToken(), "Refresh token was expired. Please make a new sign-in request");
        }
        return token;
    }

    @Override
    @Transactional
    public int deleteByUserId(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(
                () -> {
                    log.error("User not found with ID: {} during refresh token deletion.", userId);
                    return new ResourceNotFoundException("User", "id", userId);
                });
        log.info("Deleting refresh token for user ID: {}", userId);
        return refreshTokenRepository.deleteByUser(user);
    }
}
