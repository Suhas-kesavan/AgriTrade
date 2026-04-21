package com.agritradeinsights.backend.service;

/**
 * Service interface for sending emails.
 */
public interface EmailService {

    /**
     * Sends a simple plain text email asynchronously.
     * @param to Recipient email address.
     * @param subject Email subject.
     * @param text Email body content (plain text).
     */
    void sendSimpleMessage(String to, String subject, String text);

    // You could add more specific methods like sendHtmlMessage etc. later
}
