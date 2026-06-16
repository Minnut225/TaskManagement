package sdc.taskmanagement.dto.member;

import sdc.taskmanagement.enums.ProjectMemberRole;

/**
 * Request model for updating the role of a project member.
 * @version 1.0
 * @author Thanh
 */
public record UpdateMemberRoleRequest(ProjectMemberRole role) {
}
