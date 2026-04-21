package com.agritradeinsights.backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // --- Validation Errors (400 Bad Request) ---
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, List<String>>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, WebRequest request) {

        // Map using Java camelCase field names as keys internally
        Map<String, List<String>> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField(); // Get Java field name (camelCase)
            String errorMessage = error.getDefaultMessage();
            errors.computeIfAbsent(fieldName, k -> new ArrayList<>()).add(errorMessage);
        });

        // Jackson (with global SNAKE_CASE strategy) should convert the map keys
        // from camelCase (fieldName) to snake_case when creating the JSON response.
        // The desired output format is {"field_name": ["error", ...]}
        logger.warn("Validation failed for request {}: {}", request.getDescription(false) , errors);
        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }

    // --- General Errors ({ "detail": "..." }) ---

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleResourceNotFoundException(
            ResourceNotFoundException ex, WebRequest request) {
        // Directly create map matching {"detail": "message"}
        Map<String, String> errorDetail = Map.of("detail", ex.getMessage());
        logger.warn("Resource not found for request {}: {}", request.getDescription(false), ex.getMessage());
        return new ResponseEntity<>(errorDetail, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDeniedException(
            AccessDeniedException ex, WebRequest request) {
        Map<String, String> errorDetail = Map.of("detail", "Access Denied: You do not have permission to perform this action.");
        logger.warn("Access denied for request {}: {}", request.getDescription(false), ex.getMessage());
        return new ResponseEntity<>(errorDetail, HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(TokenRefreshException.class)
    public ResponseEntity<Map<String, String>> handleTokenRefreshException(
            TokenRefreshException ex, WebRequest request) {
        Map<String, String> errorDetail = Map.of("detail", ex.getMessage());
        logger.warn("Token refresh failed for request {}: {}", request.getDescription(false), ex.getMessage());
        return new ResponseEntity<>(errorDetail, HttpStatus.FORBIDDEN);
    }

    // --- Fallback Handler (500 Internal Server Error) ---
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGlobalException(
            Exception ex, WebRequest request) {
        // Log the full error for internal diagnosis
        logger.error("Internal Server Error for request {}: {}", request.getDescription(false), ex.getMessage(), ex);

        // Return generic detail message to client
        Map<String, String> errorDetail = Map.of("detail", "An internal server error occurred. Please try again later.");
        return new ResponseEntity<>(errorDetail, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
