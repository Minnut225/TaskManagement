package tma.sample.dto.project;

import tma.sample.common.enums.ProjectMemberRole;
import tma.sample.common.enums.ProjectStatus;
import tma.sample.dto.common.UserSummary;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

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


