package sdc.taskmanagement.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.dto.project.ProjectCreateData;
import sdc.taskmanagement.dto.project.ProjectCreateRequest;
import sdc.taskmanagement.dto.project.ProjectDetailData;
import sdc.taskmanagement.dto.project.ProjectSearchData;
import sdc.taskmanagement.dto.project.ProjectUpdateData;
import sdc.taskmanagement.dto.project.ProjectUpdateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusData;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusRequest;
import sdc.taskmanagement.dto.task.TaskRequest;
import sdc.taskmanagement.dto.task.TaskResponse;
import sdc.taskmanagement.dto.task.TaskSearchRequest;
import sdc.taskmanagement.dto.task.TaskSearchResponse;
import sdc.taskmanagement.dto.user.UserSummary;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.enums.ProjectStatus;
import sdc.taskmanagement.enums.TaskPriority;
import sdc.taskmanagement.enums.TaskStatus;
import sdc.taskmanagement.service.ProjectService;
import sdc.taskmanagement.service.TaskService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectControllerTest {

    @Mock
    private ProjectService projectService;

    @Mock
    private TaskService taskService;

    @InjectMocks
    private ProjectController controller;

    @Test
    void createProject_shouldDelegateAndWrapResponse() {
        ProjectCreateRequest request = new ProjectCreateRequest("Project A", "Description", ProjectStatus.NEW);
        ProjectCreateData expected = new ProjectCreateData(
                UUID.fromString("11111111-1111-1111-1111-111111111112"),
                "Project A",
                "Description",
                ProjectStatus.NEW,
                new UserSummary(UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"), "Thanh Nguyen")
        );

        when(projectService.createProject(request)).thenReturn(expected);

        ResponseEntity<ApiResponse<ProjectCreateData>> response = controller.createProject(request);

        verify(projectService).createProject(request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Create project success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void updateProject_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("22222222-2222-2222-2222-222222222223");
        ProjectUpdateRequest request = new ProjectUpdateRequest("Project B", "Updated description", ProjectStatus.IN_PROGRESS);
        ProjectUpdateData expected = new ProjectUpdateData(
                projectId,
                "Project B",
                "Updated description",
                ProjectStatus.IN_PROGRESS,
                new UserSummary(UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"), "Thanh Nguyen"),
                new UserSummary(UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"), "Reviewer")
        );

        when(projectService.updateProject(projectId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<ProjectUpdateData>> response = controller.updateProject(projectId, request);

        verify(projectService).updateProject(projectId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Update project success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void updateProjectStatus_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("33333333-3333-3333-3333-333333333334");
        ProjectUpdateStatusRequest request = new ProjectUpdateStatusRequest(ProjectStatus.DONE);
        ProjectUpdateStatusData expected = new ProjectUpdateStatusData(projectId, ProjectStatus.DONE);

        when(projectService.updateProjectStatus(projectId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<ProjectUpdateStatusData>> response = controller.updateProjectStatus(projectId, request);

        verify(projectService).updateProjectStatus(projectId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Update project status success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void deleteProject_shouldDelegateAndReturnSuccessMessage() {
        UUID projectId = UUID.fromString("44444444-4444-4444-4444-444444444445");

        ResponseEntity<ApiResponse<Void>> response = controller.deleteProject(projectId);

        verify(projectService).deleteProject(projectId);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Delete project success");
        assertThat(response.getBody().getData()).isNull();
    }

    @Test
    void searchProjects_shouldAllowNullRequestAndWrapResponse() {
        ProjectSearchData expected = new ProjectSearchData(
                List.of(new ProjectSearchData.Item(
                        UUID.fromString("55555555-5555-5555-5555-555555555556"),
                        "Project A",
                        "Description",
                        ProjectStatus.NEW,
                        new UserSummary(UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"), "Thanh Nguyen")
                )),
                new ResponsePagination(1, 10, 1, 1, false)
        );

        when(projectService.searchProjects(null)).thenReturn(expected);

        ResponseEntity<ApiResponse<ProjectSearchData>> response = controller.searchProjects(null);

        verify(projectService).searchProjects(null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Search projects success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void getProjectById_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("66666666-6666-6666-6666-666666666667");
        ProjectDetailData expected = new ProjectDetailData(
                projectId,
                "Project A",
                "Description",
                ProjectStatus.IN_PROGRESS,
                new UserSummary(UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee"), "Thanh Nguyen"),
                OffsetDateTime.parse("2026-04-01T08:00:00Z"),
                List.of(new ProjectDetailData.Member(
                        UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff"),
                        "Member One",
                        ProjectMemberRole.MEMBER
                ))
        );

        when(projectService.getProjectById(projectId)).thenReturn(expected);

        ResponseEntity<ApiResponse<ProjectDetailData>> response = controller.getProjectById(projectId);

        verify(projectService).getProjectById(projectId);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Get project success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void searchTasks_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("77777777-7777-7777-7777-777777777778");
        TaskSearchRequest request = new TaskSearchRequest();
        TaskSearchRequest.Filters filters = new TaskSearchRequest.Filters();
        filters.setTitle("Task");
        filters.setStatus("TODO");
        request.setFilters(filters);
        TaskSearchRequest.Pagination pagination = new TaskSearchRequest.Pagination();
        pagination.setPage(2);
        pagination.setPageSize(20);
        request.setPagination(pagination);
        TaskSearchRequest.Sort sort = new TaskSearchRequest.Sort();
        sort.setSortBy("createdAt");
        sort.setSortOrder("desc");
        request.setSort(sort);

        TaskSearchResponse expected = TaskSearchResponse.builder()
                .items(List.of(TaskSearchResponse.TaskItem.builder()
                        .id(UUID.fromString("88888888-8888-8888-8888-888888888889"))
                        .title("Task")
                        .description("Task description")
                        .status(TaskStatus.TODO)
                        .startDate(OffsetDateTime.parse("2026-04-01T08:00:00Z"))
                        .dueDate(OffsetDateTime.parse("2026-04-05T08:00:00Z"))
                        .build()))
                .pagination(TaskSearchResponse.Pagination.builder()
                        .page(2)
                        .pageSize(20)
                        .total(1)
                        .totalPages(1)
                        .hasNext(false)
                        .build())
                .build();

        when(taskService.search(projectId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<TaskSearchResponse>> response = controller.searchTasks(projectId, request);

        verify(taskService).search(projectId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Get tasks success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void createTask_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("99999999-9999-9999-9999-999999999990");
        TaskRequest request = new TaskRequest();
        request.setTitle("Task A");
        request.setDescription("Task description");
        request.setPriority(TaskPriority.HIGH);
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setStartDate(OffsetDateTime.parse("2026-04-01T08:00:00Z"));
        request.setDueDate(OffsetDateTime.parse("2026-04-05T08:00:00Z"));
        request.setEstimatedEffortMinutes(120);
        request.setActualEffortMinutes(60);

        TaskResponse expected = TaskResponse.builder()
                .id(UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaab"))
                .title("Task A")
                .description("Task description")
                .priority(TaskPriority.HIGH)
                .status(TaskStatus.IN_PROGRESS)
                .startDate(OffsetDateTime.parse("2026-04-01T08:00:00Z"))
                .dueDate(OffsetDateTime.parse("2026-04-05T08:00:00Z"))
                .estimatedEffortMinutes(120)
                .actualEffortMinutes(60)
                .build();

        when(taskService.create(projectId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<TaskResponse>> response = controller.createTask(projectId, request);

        verify(taskService).create(projectId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Create task success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }
}
