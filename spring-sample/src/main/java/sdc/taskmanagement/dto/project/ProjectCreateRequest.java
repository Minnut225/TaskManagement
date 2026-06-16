package sdc.taskmanagement.dto.project;

import sdc.taskmanagement.enums.ProjectStatus;

/**
 * Request DTO when creating a new project.
 * @version 1.0
 * @author Thanh
 */
public record ProjectCreateRequest(
        String name,
        String description,
        ProjectStatus status
) {
}
