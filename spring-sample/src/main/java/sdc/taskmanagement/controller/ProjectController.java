package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.constant.OpenApiDocConstants;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.common.swagger.DeleteApiResponses;
import sdc.taskmanagement.common.swagger.GetApiResponses;
import sdc.taskmanagement.common.swagger.GetByIdApiResponses;
import sdc.taskmanagement.common.swagger.PatchApiResponses;
import sdc.taskmanagement.common.swagger.PostApiResponses;
import sdc.taskmanagement.common.swagger.PutApiResponses;
import sdc.taskmanagement.dto.project.ProjectCreateData;
import sdc.taskmanagement.dto.project.ProjectCreateRequest;
import sdc.taskmanagement.dto.project.ProjectDetailData;
import sdc.taskmanagement.dto.project.ProjectSearchData;
import sdc.taskmanagement.dto.project.ProjectSearchRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateData;
import sdc.taskmanagement.dto.project.ProjectUpdateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusData;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusRequest;
import sdc.taskmanagement.dto.task.TaskRequest;
import sdc.taskmanagement.dto.task.TaskResponse;
import sdc.taskmanagement.dto.task.TaskSearchRequest;
import sdc.taskmanagement.dto.task.TaskSearchResponse;
import sdc.taskmanagement.service.ProjectService;
import sdc.taskmanagement.service.TaskService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller for project-related endpoints.
 * @version 1.0
 * @author Thanh
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiPaths.PROJECTS)
@Tag(name = "Projects", description = "Project management APIs")
@SecurityRequirement(name = OpenApiDocConstants.SECURITY_SCHEME_BEARER)
public class ProjectController {

    private final ProjectService projectService;
    private final TaskService taskService;

    /**
     * <PRE>
     * 1.Function name:
     *    createProject
     *
     * 2.The outline:
     *         Handle create project API request.
     *
     * 3.Function explanation:
     *         - Validate request body by JSON schema validator.
     *         - Delegate logic to project service.
     *         - Wrap created data by ApiResponse and return HTTP 200.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request project create request body
     * @return response entity containing created project data
     */
    @PostMapping
    @Operation(summary = "Create a new project", description = "Create a new project with provided attributes")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Create project success")
    @PostApiResponses
    public ResponseEntity<ApiResponse<ProjectCreateData>> createProject(
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/project/project-create-request.schema.json", objectName = "projectCreateRequest")
            ProjectCreateRequest request
    ) {
        ProjectCreateData data = projectService.createProject(request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Create project success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    updateProject
     *
     * 2.The outline:
     *         Handle update project API request by project id.
     *
     * 3.Function explanation:
     *         - Validate request body by JSON schema validator.
     *         - Check permission and update project.
     *         - Wrap updated data by ApiResponse and return HTTP 200.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request project update request body
     * @return response entity containing updated project data
     */
    @PutMapping(ApiPaths.PROJECT_BY_ID)
    @Operation(summary = "Update an existing project", description = "Update project details corresponding to the provided id")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Update project success")
    @PutApiResponses
    public ResponseEntity<ApiResponse<ProjectUpdateData>> updateProject(
            @PathVariable UUID projectId,
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/project/project-update-request.schema.json", objectName = "projectUpdateRequest")
            ProjectUpdateRequest request
    ) {
        ProjectUpdateData data = projectService.updateProject(projectId, request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Update project success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    updateProjectStatus
     *
     * 2.The outline:
     *         Handle update project status API request.
     *
     * 3.Function explanation:
     *         - Validate request body by JSON schema.
     *         - Update only status for the project.
     *         - Wrap updated data by ApiResponse and return HTTP 200.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request project update status request body
     * @return response entity containing updated status
     */
    @PatchMapping(ApiPaths.PROJECT_STATUS)
    @Operation(summary = "Update project status", description = "Partially update the status of an existing project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Update project status success")
    @PatchApiResponses
    public ResponseEntity<ApiResponse<ProjectUpdateStatusData>> updateProjectStatus(
            @PathVariable UUID projectId,
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/project/project-update-status-request.schema.json", objectName = "projectUpdateStatusRequest")
            ProjectUpdateStatusRequest request
    ) {
        ProjectUpdateStatusData data = projectService.updateProjectStatus(projectId, request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Update project status success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    deleteProject
     *
     * 2.The outline:
     *         Handle delete project API request by project id (soft delete).
     *
     * 3.Function explanation:
     *         - Check project existence and permission.
     *         - Perform soft delete (set deletedAt).
     *         - Wrap void response and return HTTP 200.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @return response entity indicating success
     */
    @DeleteMapping(ApiPaths.PROJECT_BY_ID)
    @Operation(summary = "Delete project", description = "Soft delete an existing project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Delete project success")
    @DeleteApiResponses
    public ResponseEntity<ApiResponse<Void>> deleteProject(@PathVariable UUID projectId) {
        projectService.deleteProject(projectId);
        return ResponseEntity.ok(ResponseBuilder.success(null, "Delete project success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    searchProjects
     *
     * 2.The outline:
     *         Handle project search API request and return standardized response.
     *
     * 3.Function explanation:
     *         - Validate request body by JSON schema validator.
     *         - Delegate searching logic to project service.
     *         - Wrap search data by ApiResponse and return HTTP 200.
     *
     * 4.Remark:
     *         Request body can be empty.
     *
     * </PRE>
     * @param request project search request body
     * @return response entity containing project search data
     * @exception BusinessException when business validation fails during search flow
     */
    @PostMapping(ApiPaths.PROJECT_SEARCH)
    @Operation(summary = "Search projects", description = "Search projects with filter, pagination, and sorting")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Search projects success")
    @GetApiResponses
    public ResponseEntity<ApiResponse<ProjectSearchData>> searchProjects(
            @RequestBody(required = false)
            @SchemaValidated(schemaPath = "schemas/project/project-search-request.schema.json", objectName = "projectSearchRequest")
            ProjectSearchRequest request
    ) {
        ProjectSearchData data = projectService.searchProjects(request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Search projects success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    getProjectById
     *
     * 2.The outline:
     *         Handle get project detail API request by project id.
     *
     * 3.Function explanation:
     *         - Receive project id from URL path.
     *         - Delegate retrieval and permission check to project service.
     *         - Wrap detail data by ApiResponse and return HTTP 200.
     *
     * 4.Remark:
     *         Access control is handled in service layer.
     *
     * </PRE>
     * @param projectId target project id
     * @return response entity containing project detail
     * @exception BusinessException when project is not found or access is denied
     */
    @GetMapping(ApiPaths.PROJECT_BY_ID)
    @Operation(summary = "Get project by id", description = "Get project detail for the specified project id")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get project success")
    @GetByIdApiResponses
    public ResponseEntity<ApiResponse<ProjectDetailData>> getProjectById(@PathVariable UUID projectId) {
        ProjectDetailData data = projectService.getProjectById(projectId);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Get project success"));
    }

    @PostMapping(ApiPaths.PROJECT_SEARCH_TASKS)
    @Operation(summary = "Search tasks in project", description = "Search tasks belonging to the specified project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get tasks success")
    @GetApiResponses
    public ResponseEntity<ApiResponse<TaskSearchResponse>> searchTasks(
            @PathVariable UUID projectId,
            @SchemaValidated(schemaPath = "schemas/task/search-tasks-request.schema.json", objectName = "taskSearchRequest")
            @RequestBody TaskSearchRequest request)
    {

        TaskSearchResponse response = taskService.search(projectId, request);
        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get tasks success")
        );
    }

    @PostMapping(ApiPaths.PROJECT_TASKS)
    @Operation(summary = "Create task in project", description = "Create a new task under the specified project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Create task success")
    @PostApiResponses
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @PathVariable UUID projectId,
            @SchemaValidated(schemaPath = "schemas/task/task-request.schema.json", objectName = "taskRequest")
            @RequestBody TaskRequest request)
    {

        TaskResponse response = taskService.create(projectId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Create task success")
        );
    }
}
