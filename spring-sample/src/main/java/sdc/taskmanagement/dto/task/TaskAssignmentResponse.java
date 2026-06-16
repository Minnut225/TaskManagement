package sdc.taskmanagement.dto.task;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TaskAssignmentResponse {

    private UUID taskId;
    private List<ProjectMemberDTO> projectMembers;

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public static class ProjectMemberDTO {
        private UUID projectMemberId;
        private String fullname;
    }
}
