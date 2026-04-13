package tma.sample.dto.email;

import tma.sample.common.enums.EmailStatus;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Response DTO for email data.
 *
 * @version 1.0
 * @author Thanh
 */
public record EmailData(
        UUID id,
        UUID projectId,
        String recipientEmail,
        String subject,
        String emailType,
        String sendGridTemplateId,
        Map<String, Object> dynamicTemplateData,
        EmailStatus status,
        String sendGridMessageId,
        String errorMessages,
        OffsetDateTime createdAt,
        OffsetDateTime sentAt
) {
}


