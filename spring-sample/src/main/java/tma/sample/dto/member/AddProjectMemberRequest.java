package tma.sample.dto.member;

import tma.sample.common.enums.ProjectMemberRole;

import java.util.UUID;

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
