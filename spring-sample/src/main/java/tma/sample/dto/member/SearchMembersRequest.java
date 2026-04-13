package tma.sample.dto.member;

import java.time.OffsetDateTime;
import tma.sample.dto.common.RequestPagination;
import tma.sample.dto.common.Sort;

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
