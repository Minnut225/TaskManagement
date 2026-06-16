package sdc.taskmanagement.dto.task;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TaskDetailResponse {
    private UUID id;
    private String title;
    private String description;
    private String priority;
    private String status;
    private OffsetDateTime startDate;
    private OffsetDateTime dueDate;
    private Integer estimatedEffortMinutes;
    private Integer actualEffortMinutes;
    private OffsetDateTime createdAt;
    private List<SubTaskResponse> subtasks;
}
