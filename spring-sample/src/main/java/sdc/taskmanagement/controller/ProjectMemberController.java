package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.common.swagger.DeleteApiResponses;
import sdc.taskmanagement.common.swagger.GetApiResponses;
import sdc.taskmanagement.common.swagger.PatchApiResponses;
import sdc.taskmanagement.common.swagger.PostApiResponses;
import sdc.taskmanagement.dto.member.AddProjectMemberRequest;
import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.RemoveMemberRequest;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.dto.member.UpdateMemberRoleRequest;
import sdc.taskmanagement.service.ProjectMemberService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller for project member-related endpoints.
 * @version 1.0
 * @author Thanh
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiPaths.PROJECTS)
@Tag(name = "Project Members", description = "Project member management APIs")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    /**
     * <PRE>
     * 1.Function name:
     *    addProjectMember
     *
     * 2.The outline:
     *         Add member into project.
     *
     * 3.Function explanation:
     *         Validate request body, call service, then return standardized response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request add member request payload
     * @return response entity with added member data
     * @exception sdc.taskmanagement.common.exception.BusinessException when member add validation or business rules fail
     */
    @PostMapping(ApiPaths.PROJECT_MEMBERS)
    @Operation(summary = "Add project member", description = "Add a member into the specified project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Add project member success")
    @PostApiResponses
    public ResponseEntity<ApiResponse<ProjectMemberData>> addProjectMember(
            @PathVariable UUID projectId,
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/project-member/add-project-member-request.schema.json", objectName = "addProjectMemberRequest")
            AddProjectMemberRequest request
    ) {
        ProjectMemberData data = projectMemberService.addProjectMember(projectId, request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Add project member success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    updateMemberRole
     *
     * 2.The outline:
     *         Update role for project member.
     *
     * 3.Function explanation:
     *         Validate request body, call service, then return standardized response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param userId target user id
     * @param request update role request payload
     * @return response entity with updated member data
     * @exception sdc.taskmanagement.common.exception.BusinessException when role update validation fails or permission checks fail
     */
    @PatchMapping(ApiPaths.PROJECT_MEMBER_ROLE)
    @Operation(summary = "Update member role", description = "Update role for project member")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Update member role success")
    @PatchApiResponses
    public ResponseEntity<ApiResponse<ProjectMemberData>> updateMemberRole(
            @PathVariable UUID projectId,
            @PathVariable UUID userId,
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/project-member/update-member-role-request.schema.json", objectName = "updateMemberRoleRequest")
            UpdateMemberRoleRequest request
    ) {
        ProjectMemberData data = projectMemberService.updateMemberRole(projectId, userId, request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Update member role success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    removeMember
     *
     * 2.The outline:
     *         Remove member from project.
     *
     * 3.Function explanation:
     *         Delegate delete operation to service and return standardized response.
     *
     * 4.Remark:
     *         Optional request body keeps compatibility with current DTO.
     *
     * </PRE>
     * @param projectId target project id
     * @param userId target user id
     * @param request optional legacy remove request payload
     * @return response entity without data
     * @exception sdc.taskmanagement.common.exception.BusinessException when member cannot be removed
     */
    @DeleteMapping(ApiPaths.PROJECT_MEMBER_BY_USER)
    @Operation(summary = "Remove project member", description = "Remove a member from the specified project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Remove member success")
    @DeleteApiResponses
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable UUID projectId,
            @PathVariable UUID userId,
            @RequestBody(required = false) RemoveMemberRequest request
    ) {
        projectMemberService.removeMember(projectId, userId, request);
        return ResponseEntity.ok(ResponseBuilder.success(null, "Remove member success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    leaveProject
     *
     * 2.The outline:
     *         Leave project by authenticated member.
     *
     * 3.Function explanation:
     *         Delegate leave operation to service where user id is resolved from current token.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @return response entity without data
     * @exception sdc.taskmanagement.common.exception.BusinessException when leave-project constraints are violated
     */
    @PutMapping(ApiPaths.PROJECT_MEMBER_LEAVE)
    @Operation(summary = "Leave project", description = "Leave the specified project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Leave project success")
    @PatchApiResponses
    public ResponseEntity<ApiResponse<Void>> leaveProject(
            @PathVariable UUID projectId
    ) {
        projectMemberService.leaveProject(projectId);
        return ResponseEntity.ok(ResponseBuilder.success(null, "Leave project success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    searchMembers
     *
     * 2.The outline:
     *         Search members in project.
     *
     * 3.Function explanation:
     *         Validate request body, call service, then return standardized response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request search request payload
     * @return response entity with member search data
     * @exception sdc.taskmanagement.common.exception.BusinessException when member search validation or business rules fail
     */
    @PostMapping(ApiPaths.PROJECT_MEMBER_SEARCH)
    @Operation(summary = "Search project members", description = "Search members in the specified project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Search members success")
    @GetApiResponses
    public ResponseEntity<ApiResponse<SearchMembersResponse>> searchMembers(
            @PathVariable UUID projectId,
            @RequestBody(required = false)
            @SchemaValidated(schemaPath = "schemas/project-member/search-members-request.schema.json", objectName = "searchMembersRequest")
            SearchMembersRequest request
    ) {
        SearchMembersResponse data = projectMemberService.searchMembers(projectId, request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Search members success"));
    }
}

