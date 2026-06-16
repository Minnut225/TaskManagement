package sdc.taskmanagement.dto.task;

import lombok.AllArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TaskAssignmentRequest {

    private UUID projectMemberId;
    private UUID newAssignmentId;
}
