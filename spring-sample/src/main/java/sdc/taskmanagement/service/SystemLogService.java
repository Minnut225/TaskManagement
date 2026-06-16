package sdc.taskmanagement.service;

import sdc.taskmanagement.dto.systemlog.SearchSystemLogsData;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsRequest;

/**
 * Service contract for system log APIs.
 * @version 1.0
 * @author Thanh
 */
public interface SystemLogService {

    /**
     * <PRE>
     * 1.Function name:
     *    getSystemLogs
     *
     * 2.The outline:
     *         Search system logs.
     *
     * 3.Function explanation:
     *         Receive search request and delegate to implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request search request
     * @return system log search payload
     */
    SearchSystemLogsData getSystemLogs(SearchSystemLogsRequest request);
}

