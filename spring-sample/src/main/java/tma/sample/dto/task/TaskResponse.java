package tma.sample.dto.task;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
public class TaskResponse {

    private UUID id;
    private String title;
    private String description;
    private String priority;
    private String status;
    private OffsetDateTime startDate;
    private OffsetDateTime dueDate;
    private Integer estimatedEffortMinutes;
    private Integer actualEffortMinutes;
}
