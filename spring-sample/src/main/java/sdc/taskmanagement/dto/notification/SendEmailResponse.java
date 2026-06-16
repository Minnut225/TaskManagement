package sdc.taskmanagement.dto.notification;

import java.util.UUID;

/**
 * Response DTO for sending emails operation result.
 *
 * @version 1.0
 * @author Thanh
 */
public record SendEmailResponse(
        int queuedCount,
        UUID batchId
) {
}

