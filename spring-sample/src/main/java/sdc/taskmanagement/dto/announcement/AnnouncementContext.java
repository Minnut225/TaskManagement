package sdc.taskmanagement.dto.announcement;

import lombok.Builder;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.ProjectStatus;

import java.util.Map;
import java.util.UUID;

/**
 * Immutable carrier for announcement data prepared in the service layer.
 * @version 1.0
 * @author Thanh
 */
@Builder
public record AnnouncementContext(
        ActionType actionType,
        EntityType entityType,
        UUID entityId,
        UUID actorId,
        String actorName,
        String projectName,
        String taskTitle,
        String labelName,
        ProjectStatus oldStatus,
        ProjectStatus newStatus,
        Map<String, Object> oldData,
        Map<String, Object> newData,
        String description
) {
}