package tma.sample.dto.task;

import lombok.Data;

import java.util.UUID;

@Data
public class TaskAssignmentDTO {

    private UUID taskId;
    private UUID projectMemberId;
}
