package sdc.taskmanagement.dto.task.tasklabel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Response DTO for task-label assignment.
 * 
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TaskLabelAssignmentDTO {

    private UUID taskId;
    private UUID labelId;
}
