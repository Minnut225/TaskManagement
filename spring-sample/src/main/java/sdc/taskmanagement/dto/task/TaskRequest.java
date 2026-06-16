package sdc.taskmanagement.dto.task;

import lombok.Setter;
import lombok.Getter;
import sdc.taskmanagement.enums.TaskPriority;
import sdc.taskmanagement.enums.TaskStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
public class TaskRequest {

    private String title;
    private String description;
    private TaskPriority priority;
    private TaskStatus status;
    private OffsetDateTime startDate;
    private OffsetDateTime dueDate;
    private Integer estimatedEffortMinutes;
    private Integer actualEffortMinutes;
    private UUID parentId;
}
