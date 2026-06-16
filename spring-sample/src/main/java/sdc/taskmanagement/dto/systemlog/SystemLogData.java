package sdc.taskmanagement.dto.systemlog;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Response DTO for system log data.
 *
 * @version 1.0
 * @author Thanh
 */
public record SystemLogData(
        UUID id,
        UUID actorId,
        String actionType,
        String entityType,
        UUID entityId,
        Map<String, Object> oldValue,
        Map<String, Object> newValue,
        String description,
        OffsetDateTime createdAt
) {
}

