package sdc.taskmanagement.dto.project;

import sdc.taskmanagement.enums.ProjectStatus;

/**
 * Request DTO for updating only project status.
 * @version 1.0
 * @author Thanh
 */
public record ProjectUpdateStatusRequest(
        ProjectStatus status
) {
}

