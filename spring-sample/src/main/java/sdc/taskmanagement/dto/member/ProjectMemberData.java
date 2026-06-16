package sdc.taskmanagement.dto.member;

import java.time.OffsetDateTime;
import java.util.UUID;

import sdc.taskmanagement.enums.ProjectMemberRole;

/**
 * DTO for project member payload.
 * @version 1.0
 * @author Thanh
 */
public record ProjectMemberData (
    UUID id,
    UUID projectId,
    UUID userId,
    ProjectMemberRole role,
    OffsetDateTime joinedAt
) {
}
