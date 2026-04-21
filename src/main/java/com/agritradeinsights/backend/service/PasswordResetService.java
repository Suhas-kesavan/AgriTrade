package com.agritradeinsights.backend.service;

/**
 * Service interface for handling password reset operations.
 */
public interface PasswordResetService {

    /**
     * Initiates the password reset process for a given email.
     * Generates a token, saves it, and sends a reset email.
     * Does not reveal if the email exists for security.
     * @param email The email address provided by the user.
     */
    void initiatePasswordReset(String email);

    /**
     * Resets the user's password using a valid reset token.
     * Validates the token, updates the password, and invalidates the token.
     * @param token The password reset token string.
     * @param newPassword The new password (plain text).
     * @throws InvalidTokenException if the token is invalid or expired.
     */
    void resetPassword(String token, String newPassword);

    // Optional: Separate validation method if needed elsewhere
    // void validatePasswordResetToken(String token);
}
