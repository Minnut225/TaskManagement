package sdc.taskmanagement.dto.task;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;
import sdc.taskmanagement.enums.TaskPriority;
import sdc.taskmanagement.enums.TaskStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskResponse {

    private UUID id;
    private String title;
    private String description;
    private TaskPriority priority;
    private TaskStatus status;
    private OffsetDateTime startDate;
    private OffsetDateTime dueDate;
    private Integer estimatedEffortMinutes;
    private Integer actualEffortMinutes;
}
