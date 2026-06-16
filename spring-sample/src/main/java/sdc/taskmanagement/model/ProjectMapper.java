package sdc.taskmanagement.model;

import org.springframework.stereotype.Component;

import sdc.taskmanagement.dto.project.ProjectCreateData;
import sdc.taskmanagement.dto.project.ProjectCreateRequest;
import sdc.taskmanagement.dto.project.ProjectDetailData;
import sdc.taskmanagement.dto.project.ProjectSearchData;
import sdc.taskmanagement.dto.project.ProjectUpdateData;
import sdc.taskmanagement.dto.project.ProjectUpdateRequest;
import sdc.taskmanagement.dto.user.UserSummary;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.enums.ProjectStatus;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * Mapper responsible for converting project entities and requests to DTOs.
 * @version 1.0
 * @author Thanh
 */
@Component
public class ProjectMapper {

    public Project toProjectEntity(ProjectCreateRequest request, User createdBy) {
        Project project = new Project();
        project.setName(request.name());
        project.setDescription(request.description());
        project.setStatus(request.status() != null ? request.status() : ProjectStatus.NEW);
        project.setCreatedBy(createdBy);
        project.setCreatedAt(OffsetDateTime.now());
        project.setUpdatedAt(OffsetDateTime.now());
        return project;
    }

    public ProjectMember toProjectMember(Project project, User user) {
        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setUser(user);
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);
        member.setJoinedAt(OffsetDateTime.now());
        return member;
    }

    public void updateProjectEntity(Project project, ProjectUpdateRequest request) {
        project.setName(request.name());
        project.setDescription(request.description());
        project.setStatus(request.status());
        project.setUpdatedAt(OffsetDateTime.now());
    }

    public ProjectCreateData mapCreateData(Project project) {
        User createdBy = project.getCreatedBy();
        UserSummary createdByDto = createdBy != null ?
                new UserSummary(createdBy.getId(), createdBy.getFullName()) : null;

        return new ProjectCreateData(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                createdByDto
        );
    }

    public ProjectUpdateData mapUpdateData(Project project, User updatedBy) {
        User createdBy = project.getCreatedBy();
        UserSummary createdByDto = createdBy != null ?
                new UserSummary(createdBy.getId(), createdBy.getFullName()) : null;
        UserSummary updatedByDto = updatedBy != null ?
                new UserSummary(updatedBy.getId(), updatedBy.getFullName()) : null;

        return new ProjectUpdateData(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                createdByDto,
                updatedByDto
        );
    }

    public ProjectSearchData.Item mapItem(Project project) {
        User createdBy = project.getCreatedBy();
        UserSummary createdByDto = createdBy != null ?
                new UserSummary(createdBy.getId(), createdBy.getFullName()) : null;

        return new ProjectSearchData.Item(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                createdByDto
        );
    }

    public ProjectDetailData mapDetail(Project project, List<ProjectMember> members) {
        User createdBy = project.getCreatedBy();
        UserSummary createdByDto = createdBy != null ?
                new UserSummary(createdBy.getId(), createdBy.getFullName()) : null;

        List<ProjectDetailData.Member> memberDtos = members.stream()
                .map(member -> new ProjectDetailData.Member(
                        member.getUser() != null ? member.getUser().getId() : null,
                        member.getUser() != null ? member.getUser().getFullName() : null,
                        member.getRole()
                ))
                .toList();

        return new ProjectDetailData(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                createdByDto,
                project.getCreatedAt(),
                memberDtos
        );
    }
}
