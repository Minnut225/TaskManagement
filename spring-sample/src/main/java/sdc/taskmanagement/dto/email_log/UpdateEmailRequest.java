package sdc.taskmanagement.dto.email_log;

import sdc.taskmanagement.enums.EmailStatus;

/**
 * Request DTO for updating email status and error message.
 * @version 1.0
 * @author Thanh
 */
public record UpdateEmailRequest(
        EmailStatus status,
        String errorMessage
) {
}

