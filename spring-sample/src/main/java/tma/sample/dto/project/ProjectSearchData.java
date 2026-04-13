package tma.sample.dto.project;

import tma.sample.common.enums.ProjectStatus;
import tma.sample.dto.common.ResponsePagination;
import tma.sample.dto.common.UserSummary;

import java.util.List;
import java.util.UUID;

/**
 * Response DTO containing project search result items and paging metadata.
 * @version 1.0
 * @author Thanh
 */
public record ProjectSearchData(
        List<Item> items,
        ResponsePagination pagination
) {
    /**
     * Summary item for a single project in search results.
     * @version 1.0
     * @author Thanh
     */
    public record Item(
            UUID id,
            String name,
            String description,
            ProjectStatus status,
            UserSummary createdBy
    ) {
    }

    /**
     * Pagination data for search results (legacy alias for ResponsePagination).
     * @version 1.0
     * @author Thanh
     */
    public record Pagination(
            int page,
            int pageSize,
            long total,
            int totalPages,
            boolean hasNext
    ) {
    }

    /**
     * Creator information (legacy alias for UserSummary).
     * @version 1.0
     * @author Thanh
     */
    public record CreatedBy(
            UUID id,
            String fullname
    ) {
    }

}


