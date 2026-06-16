package sdc.taskmanagement.dto.task.tasklabel;

import java.util.UUID;

/**
 * Request DTO for assigning a label to a task.
 * @version 1.0
 * @author Thanh
 */
public record TaskLabelAssignmentRequest(
        UUID labelId
) {
}
