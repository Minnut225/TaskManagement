package sdc.taskmanagement.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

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
import sdc.taskmanagement.model.ProjectMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class ProjectMapperTest {

    private final ProjectMapper projectMapper = new ProjectMapper();

    @Test
    void toProjectEntity_shouldDefaultStatusToNewWhenRequestStatusIsNull() {
        UUID creatorId = UUID.randomUUID();
        User createdBy = user(creatorId, "Creator User");
        ProjectCreateRequest request = new ProjectCreateRequest("Project A", "Project description", null);

        Project result = projectMapper.toProjectEntity(request, createdBy);

        assertThat(result.getName()).isEqualTo("Project A");
        assertThat(result.getDescription()).isEqualTo("Project description");
        assertThat(result.getStatus()).isEqualTo(ProjectStatus.NEW);
        assertThat(result.getCreatedBy()).isSameAs(createdBy);
        assertThat(result.getCreatedAt()).isNotNull();
        assertThat(result.getUpdatedAt()).isNotNull();
    }

    @Test
    void toProjectEntity_shouldUseProvidedStatusWhenRequestStatusIsPresent() {
        User createdBy = user(UUID.randomUUID(), "Creator User");
        ProjectCreateRequest request = new ProjectCreateRequest("Project B", "Project description", ProjectStatus.IN_PROGRESS);

        Project result = projectMapper.toProjectEntity(request, createdBy);

        assertThat(result.getName()).isEqualTo("Project B");
        assertThat(result.getDescription()).isEqualTo("Project description");
        assertThat(result.getStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
        assertThat(result.getCreatedBy()).isSameAs(createdBy);
    }

    @Test
    void toProjectMember_shouldSetManagerRoleAndJoinTimestamp() {
        Project project = project(UUID.randomUUID(), "Project A", "Project description", ProjectStatus.NEW, null, null, null);
        User user = user(UUID.randomUUID(), "Member User");

        ProjectMember result = projectMapper.toProjectMember(project, user);

        assertThat(result.getProject()).isSameAs(project);
        assertThat(result.getUser()).isSameAs(user);
        assertThat(result.getRole()).isEqualTo(ProjectMemberRole.PROJECT_MANAGER);
        assertThat(result.getJoinedAt()).isNotNull();
    }

    @Test
    void updateProjectEntity_shouldOverwriteMutableFieldsAndRefreshUpdatedAt() {
        OffsetDateTime originalUpdatedAt = OffsetDateTime.parse("2026-04-01T10:15:30Z");
        Project project = project(
                UUID.randomUUID(),
                "Project A",
                "Old description",
                ProjectStatus.NEW,
                user(UUID.randomUUID(), "Creator User"),
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                originalUpdatedAt
        );
        ProjectUpdateRequest request = new ProjectUpdateRequest("Project B", "New description", ProjectStatus.DONE);

        projectMapper.updateProjectEntity(project, request);

        assertThat(project.getName()).isEqualTo("Project B");
        assertThat(project.getDescription()).isEqualTo("New description");
        assertThat(project.getStatus()).isEqualTo(ProjectStatus.DONE);
        assertThat(project.getUpdatedAt()).isAfter(originalUpdatedAt);
    }

    @Test
    void mapCreateData_shouldMapCreatorWhenPresent() {
        UUID projectId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        User createdBy = user(creatorId, "Creator User");
        Project project = project(
                projectId,
                "Project A",
                "Project description",
                ProjectStatus.IN_PROGRESS,
                createdBy,
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                OffsetDateTime.parse("2026-04-01T10:15:30Z")
        );

        ProjectCreateData result = projectMapper.mapCreateData(project);

        assertThat(result).usingRecursiveComparison().isEqualTo(
                new ProjectCreateData(
                        projectId,
                        "Project A",
                        "Project description",
                        ProjectStatus.IN_PROGRESS,
                        new UserSummary(creatorId, "Creator User")
                )
        );
    }

    @Test
    void mapCreateData_shouldReturnNullCreatorWhenProjectCreatorIsMissing() {
        UUID projectId = UUID.randomUUID();
        Project project = project(
                projectId,
                "Project A",
                "Project description",
                ProjectStatus.IN_PROGRESS,
                null,
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                OffsetDateTime.parse("2026-04-01T10:15:30Z")
        );

        ProjectCreateData result = projectMapper.mapCreateData(project);

        assertThat(result).usingRecursiveComparison().isEqualTo(
                new ProjectCreateData(
                        projectId,
                        "Project A",
                        "Project description",
                        ProjectStatus.IN_PROGRESS,
                        null
                )
        );
    }

    @Test
    void mapUpdateData_shouldMapCreatorAndUpdaterWhenPresent() {
        UUID projectId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID updaterId = UUID.randomUUID();
        Project project = project(
                projectId,
                "Project A",
                "Project description",
                ProjectStatus.IN_PROGRESS,
                user(creatorId, "Creator User"),
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                OffsetDateTime.parse("2026-04-01T10:15:30Z")
        );
        User updatedBy = user(updaterId, "Updater User");

        ProjectUpdateData result = projectMapper.mapUpdateData(project, updatedBy);

        assertThat(result).usingRecursiveComparison().isEqualTo(
                new ProjectUpdateData(
                        projectId,
                        "Project A",
                        "Project description",
                        ProjectStatus.IN_PROGRESS,
                        new UserSummary(creatorId, "Creator User"),
                        new UserSummary(updaterId, "Updater User")
                )
        );
    }

    @Test
    void mapUpdateData_shouldReturnNullCreatedAndUpdatedUsersWhenBothAreMissing() {
        UUID projectId = UUID.randomUUID();
        Project project = project(
                projectId,
                "Project A",
                "Project description",
                ProjectStatus.IN_PROGRESS,
                null,
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                OffsetDateTime.parse("2026-04-01T10:15:30Z")
        );

        ProjectUpdateData result = projectMapper.mapUpdateData(project, null);

        assertThat(result).usingRecursiveComparison().isEqualTo(
                new ProjectUpdateData(
                        projectId,
                        "Project A",
                        "Project description",
                        ProjectStatus.IN_PROGRESS,
                        null,
                        null
                )
        );
    }

    @Test
    void mapItem_shouldMapCreatorWhenPresent() {
        UUID projectId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        Project project = project(
                projectId,
                "Project A",
                "Project description",
                ProjectStatus.DONE,
                user(creatorId, "Creator User"),
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                OffsetDateTime.parse("2026-04-01T10:15:30Z")
        );

        ProjectSearchData.Item result = projectMapper.mapItem(project);

        assertThat(result).usingRecursiveComparison().isEqualTo(
                new ProjectSearchData.Item(
                        projectId,
                        "Project A",
                        "Project description",
                        ProjectStatus.DONE,
                        new UserSummary(creatorId, "Creator User")
                )
        );
    }

    @Test
    void mapItem_shouldReturnNullCreatorWhenProjectCreatorIsMissing() {
        UUID projectId = UUID.randomUUID();
        Project project = project(
                projectId,
                "Project A",
                "Project description",
                ProjectStatus.DONE,
                null,
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                OffsetDateTime.parse("2026-04-01T10:15:30Z")
        );

        ProjectSearchData.Item result = projectMapper.mapItem(project);

        assertThat(result).usingRecursiveComparison().isEqualTo(
                new ProjectSearchData.Item(
                        projectId,
                        "Project A",
                        "Project description",
                        ProjectStatus.DONE,
                        null
                )
        );
    }

    @Test
    void mapDetail_shouldMapCreatorAndMembersWhenPresent() {
        UUID projectId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID memberUserId = UUID.randomUUID();
        User createdBy = user(creatorId, "Creator User");
        User memberUser = user(memberUserId, "Member User");
        Project project = project(
                projectId,
                "Project A",
                "Project description",
                ProjectStatus.NEW,
                createdBy,
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                OffsetDateTime.parse("2026-04-01T10:15:30Z")
        );
        ProjectMember memberWithUser = member(project, memberUser, ProjectMemberRole.PROJECT_MANAGER, OffsetDateTime.parse("2026-04-02T10:15:30Z"));
        ProjectMember memberWithoutUser = member(project, null, ProjectMemberRole.MEMBER, OffsetDateTime.parse("2026-04-02T10:16:30Z"));

        ProjectDetailData result = projectMapper.mapDetail(project, List.of(memberWithUser, memberWithoutUser));

        assertThat(result).usingRecursiveComparison().isEqualTo(
                new ProjectDetailData(
                        projectId,
                        "Project A",
                        "Project description",
                        ProjectStatus.NEW,
                        new UserSummary(creatorId, "Creator User"),
                        OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                        List.of(
                                new ProjectDetailData.Member(memberUserId, "Member User", ProjectMemberRole.PROJECT_MANAGER),
                                new ProjectDetailData.Member(null, null, ProjectMemberRole.MEMBER)
                        )
                )
        );
    }

    @Test
    void mapDetail_shouldReturnEmptyMembersAndNullCreatorWhenProjectCreatorIsMissing() {
        UUID projectId = UUID.randomUUID();
        Project project = project(
                projectId,
                "Project A",
                "Project description",
                ProjectStatus.NEW,
                null,
                OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                OffsetDateTime.parse("2026-04-01T10:15:30Z")
        );

        ProjectDetailData result = projectMapper.mapDetail(project, List.of());

        assertThat(result).usingRecursiveComparison().isEqualTo(
                new ProjectDetailData(
                        projectId,
                        "Project A",
                        "Project description",
                        ProjectStatus.NEW,
                        null,
                        OffsetDateTime.parse("2026-04-01T09:15:30Z"),
                        List.of()
                )
        );
    }

    private User user(UUID id, String fullName) {
        return User.builder()
                .id(id)
                .fullName(fullName)
                .build();
    }

    private Project project(UUID id,
                            String name,
                            String description,
                            ProjectStatus status,
                            User createdBy,
                            OffsetDateTime createdAt,
                            OffsetDateTime updatedAt) {
        return Project.builder()
                .id(id)
                .name(name)
                .description(description)
                .status(status)
                .createdBy(createdBy)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();
    }

    private ProjectMember member(Project project,
                                 User user,
                                 ProjectMemberRole role,
                                 OffsetDateTime joinedAt) {
        return ProjectMember.builder()
                .project(project)
                .user(user)
                .role(role)
                .joinedAt(joinedAt)
                .build();
    }
}
