package sdc.taskmanagement.dto.task;

import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import sdc.taskmanagement.enums.TaskStatus;

import java.util.UUID;

@Getter
@Setter
@Builder
public class SubTaskResponse {
    private UUID id;
    private String title;
    private TaskStatus status;
}
