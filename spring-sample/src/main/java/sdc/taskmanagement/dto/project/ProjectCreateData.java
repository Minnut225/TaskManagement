package sdc.taskmanagement.dto.project;

import java.util.UUID;

import sdc.taskmanagement.dto.user.UserSummary;
import sdc.taskmanagement.enums.ProjectStatus;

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
