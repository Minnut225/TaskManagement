package tma.sample.dto.project;

import tma.sample.common.enums.ProjectStatus;
import tma.sample.dto.common.UserSummary;

import java.util.UUID;

/**
 * Response DTO for created project data.
 *
 * @version 1.0
 * @author Thanh
 */
public record ProjectCreateData(
        UUID projectId,
        String name,
        String description,
        ProjectStatus status,
        UserSummary createdBy
) {
}
