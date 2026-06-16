package sdc.taskmanagement.dto.email_log;

import java.time.OffsetDateTime;

import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.enums.EmailStatus;

/**
 * Request DTO for searching emails with keyword, filter, pagination, and sort options.
 *
 * @version 1.0
 * @author Thanh
 */
public record EmailSearchRequest(
        String keywords,
        Filter filter,
        RequestPagination pagination,
        Sort sort
) {
    /**
     * Filter criteria for email search.
     *
     * @version 1.0
     * @author Thanh
     */
    public record Filter(
            EmailStatus status,
            OffsetDateTime createdFrom,
            OffsetDateTime createdTo,
            OffsetDateTime sentFrom,
            OffsetDateTime sentTo
    ) {
    }

}

