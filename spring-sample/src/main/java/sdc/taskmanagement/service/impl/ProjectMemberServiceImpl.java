package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.dto.member.AddProjectMemberRequest;
import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.RemoveMemberRequest;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.dto.member.UpdateMemberRoleRequest;
import sdc.taskmanagement.service.ProjectMemberCommandService;
import sdc.taskmanagement.service.ProjectMemberQueryService;
import sdc.taskmanagement.service.ProjectMemberService;

import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Entry point for project member service operations.
 * Delegates write and read requests to dedicated member service components.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class ProjectMemberServiceImpl implements ProjectMemberService {

    private final ProjectMemberCommandService projectMemberCommandService;
    private final ProjectMemberQueryService projectMemberQueryService;

    @Override
    public ProjectMemberData addProjectMember(UUID projectId, AddProjectMemberRequest request) {
        return projectMemberCommandService.addProjectMember(projectId, request);
    }

    @Override
    public ProjectMemberData updateMemberRole(UUID projectId, UUID userId, UpdateMemberRoleRequest request) {
        return projectMemberCommandService.updateMemberRole(projectId, userId, request);
    }

    @Override
    public void removeMember(UUID projectId, UUID userId, RemoveMemberRequest request) {
        projectMemberCommandService.removeMember(projectId, userId, request);
    }

    @Override
    public void leaveProject(UUID projectId) {
        projectMemberCommandService.leaveProject(projectId);
    }

    @Override
    public SearchMembersResponse searchMembers(UUID projectId, SearchMembersRequest request) {
        return projectMemberQueryService.searchMembers(projectId, request);
    }
}
