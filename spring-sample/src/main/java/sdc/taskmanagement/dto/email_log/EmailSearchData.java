package sdc.taskmanagement.dto.email_log;

import java.util.List;

import sdc.taskmanagement.common.response.metadata.ResponsePagination;

/**
 * Response DTO containing email search result items and pagination metadata.
 * @version 1.0
 * @author Thanh
 */
public record EmailSearchData(
        List<EmailRecord> items,
        ResponsePagination pagination
) {
}

