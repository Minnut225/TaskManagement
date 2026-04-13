package tma.sample.dto.email;

import tma.sample.common.enums.EmailType;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Request DTO for sending emails to multiple recipients with email type and dynamic data.
 *
 * @version 1.0
 * @author Thanh
 */
public record SendEmailsRequest(
        UUID projectId,
        EmailType emailType,
        List<Recipient> recipients
) {
    /**
     * Email recipient with email address and dynamic template data.
     *
     * @version 1.0
     * @author Thanh
     */
    public record Recipient(
            String email,
            Map<String, Object> dynamicData
    ) {
    }

}

