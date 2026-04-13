package tma.sample.dto.email;

import java.util.UUID;

/**
 * Response DTO for sending emails operation result.
 *
 * @version 1.0
 * @author Thanh
 */
public record SendEmailsData(
        int queuedCount,
        UUID batchId
) {
}

