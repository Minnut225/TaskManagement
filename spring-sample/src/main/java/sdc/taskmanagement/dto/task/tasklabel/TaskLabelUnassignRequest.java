package sdc.taskmanagement.dto.task.tasklabel;

import java.util.UUID;

/**
 * Request DTO for unassigning a label from a task.
 * @version 1.0
 * @author Thanh
 */
public record TaskLabelUnassignRequest(
        UUID labelId
) {
}

