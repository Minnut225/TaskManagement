package sdc.taskmanagement.dto.member;

import java.util.UUID;

import sdc.taskmanagement.enums.ProjectMemberRole;

/**
 * Request DTO for adding a member to a project.
 * @version 1.0
 * @author Thanh
 */

public record AddProjectMemberRequest (
    UUID userId,
    ProjectMemberRole role
) {

}
