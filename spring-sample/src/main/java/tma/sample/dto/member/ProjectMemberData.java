package tma.sample.dto.member;

import tma.sample.common.enums.ProjectMemberRole;

import java.time.OffsetDateTime;
import java.util.UUID;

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
