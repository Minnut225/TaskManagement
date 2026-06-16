package sdc.taskmanagement.dto.project;

import java.util.UUID;

import sdc.taskmanagement.enums.ProjectStatus;

/**
 * Response DTO for project status update operation.
 * @version 1.0
 * @author Thanh
 */
public record ProjectUpdateStatusData(
        UUID projectId,
        ProjectStatus status
) {
}

