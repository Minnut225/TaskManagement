package sdc.taskmanagement.model;

/**
 * Typed payload for task-assignment email template.
 * @version 1.0
 * @author Thanh
 */
public record TaskAssignmentEmailData(
        String memberName,
        String taskName,
        String projectName,
        String dueDate,
        String taskDescription,
        String taskUrl
) implements EmailData {
}

