package sdc.taskmanagement.model;

import org.springframework.stereotype.Component;

import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.entity.ProjectMember;

/**
 * Mapper responsible for converting project member entities to response DTOs.
 * @version 1.0
 * @author Thanh
 */
@Component
public class ProjectMemberMapper {

    public ProjectMemberData mapMemberData(ProjectMember member) {
        return new ProjectMemberData(
                member.getId(),
                member.getProject() != null ? member.getProject().getId() : null,
                member.getUser() != null ? member.getUser().getId() : null,
                member.getRole(),
                member.getJoinedAt()
        );
    }

    public SearchMembersResponse.Member mapSearchItem(ProjectMember member) {
        return new SearchMembersResponse.Member(
                member.getId() != null ? member.getId().toString() : null,
                member.getProject() != null && member.getProject().getId() != null ? member.getProject().getId().toString() : null,
                member.getUser() != null && member.getUser().getId() != null ? member.getUser().getId().toString() : null,
                member.getRole() != null ? member.getRole().name() : null,
                member.getJoinedAt() != null ? member.getJoinedAt().toString() : null
        );
    }
}
