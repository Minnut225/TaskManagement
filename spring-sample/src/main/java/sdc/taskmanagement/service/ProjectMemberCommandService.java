package sdc.taskmanagement.service;

import java.util.UUID;

import sdc.taskmanagement.dto.member.AddProjectMemberRequest;
import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.RemoveMemberRequest;
import sdc.taskmanagement.dto.member.UpdateMemberRoleRequest;

/**
 * Service contract for project member write operations.
 * @version 1.0
 * @author Thanh
 */
public interface ProjectMemberCommandService {

    ProjectMemberData addProjectMember(UUID projectId, AddProjectMemberRequest request);

    ProjectMemberData updateMemberRole(UUID projectId, UUID userId, UpdateMemberRoleRequest request);

    void removeMember(UUID projectId, UUID userId, RemoveMemberRequest request);

    void leaveProject(UUID projectId);
}
