package tma.sample.dto.task;

import jakarta.validation.constraints.*;
import lombok.Data;
import tma.sample.common.enums.TaskPriority;
import tma.sample.common.enums.TaskStatus;

import java.time.OffsetDateTime;

@Data
public class TaskRequest {

    private String title;
    private String description;
    private TaskPriority priority;
    private TaskStatus status;
    private OffsetDateTime startDate;
    private OffsetDateTime dueDate;
    private Integer estimatedEffortMinutes;
    private Integer actualEffortMinutes;
}
