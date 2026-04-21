// dto/AdminActivityDto.java
package com.agritradeinsights.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;

@Getter @Setter @AllArgsConstructor
public class AdminActivityDto {
    private Instant timestamp;
    private String type; // e.g., "NEW_USER", "NEW_REQUEST", "NEW_CONTENT"
    private String description; // e.g., "User farmer@x.com registered", "Support request #123 submitted"
    private Long relatedItemId; // e.g., User ID, Request ID, Content ID
    private Long actorUserId; // Optional: ID of user performing action (if not system generated)
}
