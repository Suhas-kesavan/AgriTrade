package com.agritradeinsights.backend.entity.enums;

public enum AlertStatus {
    ACTIVE,      // Currently active and visible
    ACKNOWLEDGED, // Officer might acknowledge, but still visible to users
    RESOLVED,    // Issue addressed, alert might be hidden or shown as resolved
    EXPIRED,     // Past its expiry date
    DRAFT        // Created but not yet published
}
