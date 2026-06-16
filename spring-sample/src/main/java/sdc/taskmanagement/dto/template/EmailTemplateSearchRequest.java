package sdc.taskmanagement.dto.template;

import java.time.OffsetDateTime;

import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.enums.EmailType;

/**
 * Request DTO for searching email templates with keyword, filter, pagination, and sort options.
 * @version 1.0
 * @author Thanh
 */
public record EmailTemplateSearchRequest(
        String keywords,
        Filter filter,
        RequestPagination pagination,
        Sort sort
) {
    /**
     * Filter criteria for email template search.
     * @version 1.0
     * @author Thanh
     */
    public record Filter(
            EmailType emailType,
            Boolean isActive,
            Integer version,
            OffsetDateTime createdFrom,
            OffsetDateTime createdTo,
            OffsetDateTime updatedFrom,
            OffsetDateTime updatedTo
    ) {
    }

}