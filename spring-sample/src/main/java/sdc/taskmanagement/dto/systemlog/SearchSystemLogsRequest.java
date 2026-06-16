package sdc.taskmanagement.dto.systemlog;

import java.time.OffsetDateTime;

import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.enums.EntityType;

/**
 * Request DTO for searching system logs with keyword, filter, pagination, and sort options.
 *
 * @version 1.0
 * @author Thanh
 */
public record SearchSystemLogsRequest(
        String keywords,
        Filter filter,
        RequestPagination pagination,
        Sort sort
) {
    /**
     * Filter criteria for system logs search.
     *
     * @version 1.0
     * @author Thanh
     */
    public record Filter(
            EntityType entityType,
            OffsetDateTime createdFrom,
            OffsetDateTime createdTo
    ) {
    }

}

