package sdc.taskmanagement.dto.email_log;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import sdc.taskmanagement.enums.EmailStatus;

/**
 * Response DTO for email data.
 *
 * @version 1.0
 * @author Thanh
 */
public record EmailRecord(
        UUID id,
        String recipientEmail,
        String subject,
        String emailType,
        Map<String, Object> payload,
        UUID templateId,
        String templateSnapshot,
        Integer templateVersion,
        EmailStatus status,
        String errorMessage,
        UUID batchId,
        OffsetDateTime createdAt,
        OffsetDateTime sentAt
) {
}


