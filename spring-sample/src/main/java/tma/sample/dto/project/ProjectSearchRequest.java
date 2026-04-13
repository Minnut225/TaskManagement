package tma.sample.dto.project;

import tma.sample.common.enums.ProjectStatus;
import tma.sample.dto.common.RequestPagination;
import tma.sample.dto.common.Sort;

import java.time.OffsetDateTime;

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

