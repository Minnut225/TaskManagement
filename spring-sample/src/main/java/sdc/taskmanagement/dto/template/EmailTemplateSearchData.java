package sdc.taskmanagement.dto.template;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.enums.EmailType;

/**
 * Response DTO containing email template search result items and pagination metadata.
 * @version 1.0
 * @author Thanh
 */
public record EmailTemplateSearchData(
        List<Item> items,
        ResponsePagination pagination
) {
    /**
     * Summary item for a single email template in search results.
     * @version 1.0
     * @author Thanh
     */
    public record Item(
            UUID templateId,
            Integer version,
            EmailType emailType,
            String subject,
            String content,
            Boolean isActive,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }
}