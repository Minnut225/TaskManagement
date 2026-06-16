package sdc.taskmanagement.model;

/**
 * Typed payload for update-task-status email template.
 * @version 1.0
 * @author Thanh
 */
public record UpdateTaskStatusEmailData(
        String pmName,
        String memberName,
        String taskName,
        String oldStatus,
        String newStatus,
        String updateTime,
        String projectDashboardUrl
) implements EmailData {
}

