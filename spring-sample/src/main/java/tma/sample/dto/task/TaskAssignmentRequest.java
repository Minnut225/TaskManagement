package tma.sample.dto.task;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class TaskAssignmentRequest {

    @NotNull(message = "projectMemberId is required")
    private UUID projectMemberId;
}
