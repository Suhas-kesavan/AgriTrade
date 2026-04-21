package com.agritradeinsights.backend.service;

import com.agritradeinsights.backend.entity.PasswordResetToken;
import com.agritradeinsights.backend.entity.User;
import com.agritradeinsights.backend.exception.InvalidTokenException;
import com.agritradeinsights.backend.exception.ResourceNotFoundException; // If needed
import com.agritradeinsights.backend.repository.PasswordResetTokenRepository;
import com.agritradeinsights.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetServiceImpl.class);

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordResetTokenRepository tokenRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private EmailService emailService; // Inject EmailService

    @Value("${app.frontend.base-url}")
    private String frontendBaseUrl;

     @Value("${app.frontend.password-reset-path}")
    private String frontendPasswordResetPath;

    @Value("${jwt.password.reset.duration.minutes}")
    private long passwordResetDurationMinutes;

    @Override
    public void initiatePasswordReset(String email) {
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {
            log.warn("Password reset requested for non-existent email: {}", email);
            return;
        }

        User user = userOptional.get();
        log.info("Initiating password reset for user: {}", email);
        tokenRepository.deleteByUser(user); // Invalidate old tokens

        String token = UUID.randomUUID().toString();
        // Calculate expiry date using the injected duration
        Instant expiryDate = Instant.now().plus(passwordResetDurationMinutes, ChronoUnit.MINUTES);

        // Pass expiry date to the constructor
        PasswordResetToken resetToken = new PasswordResetToken(user, token, expiryDate);
        tokenRepository.save(resetToken);

        String resetUrl = frontendBaseUrl.replaceAll("/$", "") +
                frontendPasswordResetPath.replaceAll("/$", "") +
                "?token=" + token;

        String subject = "Reset Your AgriTradeInsights Password";
        // Use the injected duration value in the email text
        String text = String.format("Hello %s,\n\n" +
                        "You requested a password reset. Click the link below to set a new password:\n" +
                        "%s\n\n" +
                        "This link will expire in %d minutes.\n\n" + // Use %d for long/int
                        "If you didn't request this, please ignore this email.\n\n" +
                        "Thanks,\nThe AgriTradeInsights Team",
                user.getFirstName() != null ? user.getFirstName() : "User",
                resetUrl,
                passwordResetDurationMinutes); // Use injected value

        emailService.sendSimpleMessage(user.getEmail(), subject, text);
        log.info("Password reset email initiated for {}", email);
    }

    @Override
    public void resetPassword(String token, String newPassword) {
        // 1. Validate Token
        PasswordResetToken passwordResetToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidTokenException("Password Reset", "Token not found"));

        if (passwordResetToken.isExpired()) {
            tokenRepository.delete(passwordResetToken);
            throw new InvalidTokenException("Password Reset", "Token has expired");
        }

        // 2. Get User
        User user = passwordResetToken.getUser();
        if (user == null) {
             // Should not happen if DB constraints are set, but check anyway
              tokenRepository.delete(passwordResetToken); // Clean up invalid token
             throw new InvalidTokenException("Password Reset", "Token is not associated with a user");
        }

        log.info("Resetting password for user: {}", user.getEmail());
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        tokenRepository.delete(passwordResetToken); // Delete used token
        log.info("Password successfully reset for user: {}", user.getEmail());
        // emailService.sendSimpleMessage(user.getEmail(), "Your Password Has Been Reset", "Your password was successfully changed.");
    }
}
