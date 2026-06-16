package sdc.taskmanagement.dto.project;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import sdc.taskmanagement.dto.user.UserSummary;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.enums.ProjectStatus;

/**
 * Response DTO containing project detail data.
 * @version 1.0
 * @author Thanh
 */
public record ProjectDetailData(
        UUID id,
        String name,
        String description,
        ProjectStatus status,
        UserSummary createdBy,
        OffsetDateTime createdAt,
        List<Member> members
) {
    /**
     * Member information shown in project detail response.
     * @version 1.0
     * @author Thanh
     */
    public record Member(
            UUID userId,
            String fullname,
            ProjectMemberRole projectRole
    ) {
    }

    /**
     * Creator information (legacy alias for UserSummary).
     * @version 1.0
     * @author Thanh
     */
    public record CreatedBy(
            UUID id,
            String fullname
    ) {
    }
}


