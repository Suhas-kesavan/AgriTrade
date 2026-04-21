package com.agritradeinsights.backend.entity.enums;

public enum RequestStatus {
    PENDING,        // Submitted, awaiting review
    IN_PROGRESS,    // Actively being worked on
    RESOLVED,       // Action completed, user might confirm
    CLOSED,         // Final state, no further action
    REJECTED        // Request denied
}
