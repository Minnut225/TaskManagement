package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.common.swagger.GetApiResponses;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsData;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsRequest;
import sdc.taskmanagement.service.SystemLogService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for system-log related endpoints.
 * @version 1.0
 * @author Thanh
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiPaths.SYSTEM_LOGS)
@Tag(name = "System Logs", description = "System log search APIs")
public class SystemLogController {

    private final SystemLogService systemLogService;

    /**
     * <PRE>
     * 1.Function name:
     *    getSystemLogs
     *
     * 2.The outline:
     *         Search system logs.
     *
     * 3.Function explanation:
     *         Validate request body, call service, then return standardized response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request search system logs request payload
     * @return response entity with system logs data
     * @exception sdc.taskmanagement.common.exception.BusinessException when log-search validation or business constraints fail
     */
    @PostMapping
    @Operation(summary = "Search system logs", description = "Search system logs with filter and pagination")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get system logs success")
    @GetApiResponses
    public ResponseEntity<ApiResponse<SearchSystemLogsData>> getSystemLogs(
            @RequestBody(required = false)
            @SchemaValidated(schemaPath = "schemas/system_log/search-systemlogs-request.schema.json", objectName = "searchSystemLogsRequest")
            SearchSystemLogsRequest request
    ) {
        SearchSystemLogsData data = systemLogService.getSystemLogs(request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Get system logs success"));
    }
}

