package sdc.taskmanagement.dto.notification;

import java.util.List;
import java.util.Map;

import sdc.taskmanagement.enums.EmailType;

/**
 * Request DTO for sending emails in bulk using backend-built dynamic data.
 *
 * @author Thanh
 * @version 1.0
 */
public record SendEmailRequest(
        EmailType emailType,
        Map<String, Object> payload,
        List<String> recipients
) {

}

