package tma.sample.dto.systemlog;

import tma.sample.common.enums.EntityType;
import tma.sample.dto.common.RequestPagination;
import tma.sample.dto.common.Sort;

import java.time.OffsetDateTime;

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

