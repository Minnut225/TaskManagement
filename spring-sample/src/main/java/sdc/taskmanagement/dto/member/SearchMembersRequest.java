package sdc.taskmanagement.dto.member;

import java.time.OffsetDateTime;

import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;

/**
 * Request model for searching project members.
 * @version 1.0
 * @author Thanh
 */
public record SearchMembersRequest(
        String keywords,
        Filter filter,
        RequestPagination pagination,
        Sort sort
) {
    public record Filter(OffsetDateTime joinedFrom, OffsetDateTime joinedTo) {}
}
