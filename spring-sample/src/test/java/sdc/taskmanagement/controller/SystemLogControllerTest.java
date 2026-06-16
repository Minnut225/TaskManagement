package sdc.taskmanagement.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsData;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsRequest;
import sdc.taskmanagement.dto.systemlog.SystemLogData;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.service.SystemLogService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemLogControllerTest {

    @Mock
    private SystemLogService systemLogService;

    @InjectMocks
    private SystemLogController controller;

    @Test
    void getSystemLogs_shouldAllowNullRequestAndWrapResponse() {
        SearchSystemLogsData expected = new SearchSystemLogsData(
                List.of(new SystemLogData(
                        UUID.fromString("11111111-1111-1111-1111-111111111131"),
                        UUID.fromString("22222222-2222-2222-2222-222222222231"),
                        "CREATE",
                        EntityType.PROJECT.name(),
                        UUID.fromString("33333333-3333-3333-3333-333333333331"),
                        Map.of("name", "Old Project"),
                        Map.of("name", "New Project"),
                        "Created project",
                        OffsetDateTime.parse("2026-04-01T08:00:00Z")
                )),
                new ResponsePagination(1, 10, 1, 1, false)
        );

        when(systemLogService.getSystemLogs(null)).thenReturn(expected);

        ResponseEntity<ApiResponse<SearchSystemLogsData>> response = controller.getSystemLogs(null);

        verify(systemLogService).getSystemLogs(null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Get system logs success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void getSystemLogs_shouldPassThroughRequest() {
        SearchSystemLogsRequest request = new SearchSystemLogsRequest(
                "project",
                new SearchSystemLogsRequest.Filter(
                        EntityType.PROJECT,
                        OffsetDateTime.parse("2026-04-01T00:00:00Z"),
                        OffsetDateTime.parse("2026-04-02T00:00:00Z")
                ),
                new RequestPagination(3, 25),
                new Sort("createdAt", "DESC")
        );
        SearchSystemLogsData expected = new SearchSystemLogsData(List.of(), new ResponsePagination(3, 25, 0, 0, false));

        when(systemLogService.getSystemLogs(request)).thenReturn(expected);

        ResponseEntity<ApiResponse<SearchSystemLogsData>> response = controller.getSystemLogs(request);

        verify(systemLogService).getSystemLogs(request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData()).isSameAs(expected);
    }
}
