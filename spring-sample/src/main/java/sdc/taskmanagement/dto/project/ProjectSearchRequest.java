package sdc.taskmanagement.dto.project;

import java.time.OffsetDateTime;

import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.enums.ProjectStatus;

/**
 * Request DTO for searching projects with keyword, filter, pagination, and sort options.
 * @version 1.0
 * @author Thanh
 */
public record ProjectSearchRequest(
        String keywords,
        Filter filter,
        RequestPagination pagination,
        Sort sort
) {
    /**
     * Filter criteria for project search.
     * @version 1.0
     * @author Thanh
     */
    public record Filter(
            ProjectStatus status,
            OffsetDateTime createdFrom,
            OffsetDateTime createdTo
    ) {
    }

}

