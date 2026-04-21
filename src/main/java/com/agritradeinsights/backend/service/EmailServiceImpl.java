package com.agritradeinsights.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async; // Import Async
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    @Autowired
    private JavaMailSender emailSender;

    @Value("${spring.mail.from:#{null}}") // Optional from address
    private String fromAddress;

    @Override
    @Async // Execute this method asynchronously
    public void sendSimpleMessage(String to, String subject, String text) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            // Set 'from' only if configured, otherwise sender uses username
            if (fromAddress != null && !fromAddress.isBlank()) {
                message.setFrom(fromAddress);
            }
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);

            emailSender.send(message);
            log.info("Email sent successfully to {}", to);
        } catch (MailException exception) {
            log.error("Error sending email to {}: {}", to, exception.getMessage());
            // Handle exception appropriately - maybe log to a monitoring system
            // Re-throwing might stop processing if not handled upstream
        }
    }
}
