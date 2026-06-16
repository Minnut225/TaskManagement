package sdc.taskmanagement.dto.systemlog;

import java.util.List;

import sdc.taskmanagement.common.response.metadata.ResponsePagination;

/**
 * Response DTO containing system log search result items and pagination metadata.
 * @version 1.0
 * @author Thanh
 */
public record SearchSystemLogsData(
        List<SystemLogData> items,
        ResponsePagination pagination
) {
}

