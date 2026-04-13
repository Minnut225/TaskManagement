package tma.sample.dto.project;

import tma.sample.common.enums.ProjectStatus;

/**
 * Request DTO when updating an existing project.
 * @version 1.0
 * @author Thanh
 */
public record ProjectUpdateRequest(
        String name,
        String description,
        ProjectStatus status
) {
}
