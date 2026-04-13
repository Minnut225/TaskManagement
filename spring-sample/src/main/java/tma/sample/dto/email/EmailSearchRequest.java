package tma.sample.dto.email;

import tma.sample.common.enums.EmailStatus;
import tma.sample.dto.common.RequestPagination;
import tma.sample.dto.common.Sort;

import java.time.OffsetDateTime;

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

