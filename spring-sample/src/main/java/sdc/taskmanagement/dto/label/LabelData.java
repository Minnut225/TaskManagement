package sdc.taskmanagement.dto.label;

import lombok.Builder;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Response DTO for label data.
 *
 * @version 1.0
 * @author Thanh
 */
@Builder
public record LabelData(
        UUID id,
        String name,
        String colorCode,
        OffsetDateTime createdAt
) {
}
