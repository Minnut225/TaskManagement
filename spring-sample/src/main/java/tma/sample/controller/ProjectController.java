package tma.sample.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tma.sample.common.constant.ApiPaths;
import tma.sample.common.response.ApiResponse;
import tma.sample.common.response.ResponseBuilder;
import tma.sample.dto.project.ProjectDetailData;
import tma.sample.dto.project.ProjectSearchData;
import tma.sample.dto.project.ProjectSearchRequest;
import tma.sample.service.project.ProjectService;
import tma.sample.service.project.impl.ProjectSearchRequestSchemaValidator;

import java.util.UUID;

/**
 * REST controller for project-related endpoints.
 * @version 1.0
 * @author Thanh
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiPaths.PROJECTS)
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectSearchRequestSchemaValidator projectSearchRequestSchemaValidator;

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
     * @exception MethodArgumentNotValidException when schema validation fails
     */
    @PostMapping(ApiPaths.PROJECT_SEARCH)
    public ResponseEntity<ApiResponse<ProjectSearchData>> searchProjects(
            @RequestBody(required = false) ProjectSearchRequest request
    ) throws MethodArgumentNotValidException {
        projectSearchRequestSchemaValidator.validate(request);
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
     */
    @GetMapping(ApiPaths.PROJECT_BY_ID)
    public ResponseEntity<ApiResponse<ProjectDetailData>> getProjectById(@PathVariable UUID projectId) {
        ProjectDetailData data = projectService.getProjectById(projectId);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Get project success"));
    }
}
