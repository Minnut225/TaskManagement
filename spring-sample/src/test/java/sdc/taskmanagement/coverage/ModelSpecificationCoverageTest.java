package sdc.taskmanagement.coverage;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;
import sdc.taskmanagement.dto.user.UserSearchRequest;
import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.entity.Label;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.Task;
import sdc.taskmanagement.entity.TaskAssignment;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.enums.TaskStatus;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.enums.UserStatus;
import sdc.taskmanagement.model.EmailTemplateSpecificationBuilder;
import sdc.taskmanagement.model.ProjectMemberSpecificationBuilder;
import sdc.taskmanagement.model.TaskSpecification;
import sdc.taskmanagement.model.UserSpecification;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

class ModelSpecificationCoverageTest {

    private final EmailTemplateSpecificationBuilder emailTemplateSpecificationBuilder = new EmailTemplateSpecificationBuilder();
    private final ProjectMemberSpecificationBuilder projectMemberSpecificationBuilder = new ProjectMemberSpecificationBuilder();

    @Test
    void taskSpecification_shouldExerciseAllBranches() {
        TaskCriteriaFixtures fixtures = new TaskCriteriaFixtures();
        UUID projectId = UUID.randomUUID();

        assertThatCode(() -> TaskSpecification.hasNoDeletedAt().toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasProjectId(projectId).toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasProjectId(null).toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasTitle("  Task Alpha  ").toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasTitle(null).toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasStatus(TaskStatus.TODO.name().toLowerCase()).toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasStatus("invalid-status").toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasLabel(" urgent ").toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasLabel("   ").toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasAssignee(" alice ").toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasAssignee(" ").toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.hasNoParent().toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();
        assertThatCode(() -> TaskSpecification.distinct().toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        verify(fixtures.root).get("deletedAt");
        verify(fixtures.root).get("project");
        verify(fixtures.projectPath).get("id");
        verify(fixtures.root).get("title");
        verify(fixtures.root).get("status");
        verify(fixtures.root).join("labels", JoinType.LEFT);
        verify(fixtures.root).join("assignments", JoinType.LEFT);
        verify(fixtures.projectMemberJoin).join("user", JoinType.LEFT);
        verify(fixtures.root).get("parentTask");
        verify(fixtures.query, atLeast(3)).distinct(true);
    }

    @Test
    void userSpecification_shouldExerciseKeywordAndFilterBranches() {
        UserCriteriaFixtures fixtures = new UserCriteriaFixtures();

        UserSearchRequest emptyRequest = new UserSearchRequest();
        assertThatCode(() -> UserSpecification.build(emptyRequest).toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        UserSearchRequest request = new UserSearchRequest();
        request.setKeyword(" Admin ");
        UserSearchRequest.Filters filters = new UserSearchRequest.Filters();
        filters.setEmail(" user@example.com ");
        filters.setUsername(" Alice ");
        filters.setRole(UserRole.ADMIN);
        filters.setIsActive(UserStatus.ACTIVATE);
        request.setFilters(filters);

        assertThatCode(() -> UserSpecification.build(request).toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        verify(fixtures.root, atLeast(1)).get("username");
        verify(fixtures.root, atLeast(1)).get("email");
        verify(fixtures.root, atLeast(1)).get("role");
        verify(fixtures.root, atLeast(1)).get("isActive");
    }

    @Test
    void projectMemberSpecificationBuilder_shouldExerciseKeywordAndDateBranches() {
        ProjectMemberCriteriaFixtures fixtures = new ProjectMemberCriteriaFixtures();
        UUID projectId = UUID.randomUUID();

        assertThatCode(() -> projectMemberSpecificationBuilder.buildSpecification(projectId, null)
                .toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder)).doesNotThrowAnyException();

        SearchMembersRequest request = new SearchMembersRequest(
                " member ",
                new SearchMembersRequest.Filter(
                        OffsetDateTime.parse("2026-04-09T08:00:00Z"),
                        OffsetDateTime.parse("2026-04-10T08:00:00Z")
                ),
                new RequestPagination(1, 10),
                new Sort("id", "asc")
        );

        assertThatCode(() -> projectMemberSpecificationBuilder.buildSpecification(projectId, request)
                .toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder)).doesNotThrowAnyException();

        verify(fixtures.root, atLeast(1)).get("deletedAt");
        verify(fixtures.root, atLeast(1)).get("project");
        verify(fixtures.projectPath, atLeast(1)).get("id");
        verify(fixtures.root, atLeast(1)).get("user");
        verify(fixtures.userPath, atLeast(1)).get("username");
        verify(fixtures.userPath, atLeast(1)).get("fullName");
        verify(fixtures.userPath, atLeast(1)).get("email");
        verify(fixtures.root, atLeast(1)).get("joinedAt");
    }

    @Test
    void emailTemplateSpecificationBuilder_shouldExerciseKeywordAndFilterBranches() {
        EmailTemplateCriteriaFixtures fixtures = new EmailTemplateCriteriaFixtures();

        assertThatCode(() -> emailTemplateSpecificationBuilder.buildSpecification(null)
                .toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder)).doesNotThrowAnyException();

        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                " reminder ",
                new EmailTemplateSearchRequest.Filter(
                        EmailType.TASK_ASSIGNMENT,
                        Boolean.TRUE,
                        7,
                        OffsetDateTime.parse("2026-04-01T10:15:30Z"),
                        OffsetDateTime.parse("2026-04-02T10:15:30Z"),
                        OffsetDateTime.parse("2026-04-03T10:15:30Z"),
                        OffsetDateTime.parse("2026-04-04T10:15:30Z")
                ),
                new RequestPagination(1, 10),
                new Sort("id", "asc")
        );

        Specification<EmailTemplate> specification = emailTemplateSpecificationBuilder.buildSpecification(request);
        assertThatCode(() -> specification.toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        verify(fixtures.root, atLeast(1)).get("subject");
        verify(fixtures.root, atLeast(1)).get("content");
        verify(fixtures.root, atLeast(1)).get("emailType");
        verify(fixtures.root, atLeast(1)).get("isActive");
        verify(fixtures.root, atLeast(1)).get("id");
        verify(fixtures.idPath, atLeast(1)).get("version");
        verify(fixtures.root, atLeast(2)).get("createdAt");
        verify(fixtures.root, atLeast(2)).get("updatedAt");
    }

    private static final class TaskCriteriaFixtures {
        private final CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        private final CriteriaQuery<Task> query = mockCriteriaQuery();
        private final Root<Task> root = mockRoot();
        private final Path<OffsetDateTime> deletedAtPath = mockPath();
        private final Path<Object> projectPath = mockPath();
        private final Path<UUID> projectIdPath = mockPath();
        private final Path<String> titlePath = mockPath();
        private final Path<TaskStatus> statusPath = mockPath();
        private final Join<Task, Label> labelsJoin = mockJoin();
        private final Path<String> labelNamePath = mockPath();
        private final Join<Task, TaskAssignment> assignmentsJoin = mockJoin();
        private final Join<TaskAssignment, ProjectMember> projectMemberJoin = mockJoin();
        private final Join<ProjectMember, User> userJoin = mockJoin();
        private final Path<String> usernamePath = mockPath();
        private final Path<Task> parentTaskPath = mockPath();

        private TaskCriteriaFixtures() {
            when(root.<OffsetDateTime>get("deletedAt")).thenReturn(deletedAtPath);
            when(root.<Object>get("project")).thenReturn(projectPath);
            when(projectPath.<UUID>get("id")).thenReturn(projectIdPath);
            when(root.<String>get("title")).thenReturn(titlePath);
            when(root.<TaskStatus>get("status")).thenReturn(statusPath);
                        when((Join) root.join("labels", JoinType.LEFT)).thenReturn((Join) labelsJoin);
                        when(labelsJoin.<String>get("name")).thenReturn(labelNamePath);
                        when((Join) root.join("assignments", JoinType.LEFT)).thenReturn((Join) assignmentsJoin);
                        when((Join) assignmentsJoin.join("projectMember", JoinType.LEFT)).thenReturn((Join) projectMemberJoin);
                        when((Join) projectMemberJoin.join("user", JoinType.LEFT)).thenReturn((Join) userJoin);
            when(userJoin.<String>get("username")).thenReturn(usernamePath);
            when(root.<Task>get("parentTask")).thenReturn(parentTaskPath);
        }
    }

    private static final class UserCriteriaFixtures {
        private final CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        private final CriteriaQuery<User> query = mockCriteriaQuery();
        private final Root<User> root = mockRoot();

        private UserCriteriaFixtures() {
            when(root.<String>get("username")).thenReturn(mockPath());
            when(root.<String>get("email")).thenReturn(mockPath());
            when(root.<UserRole>get("role")).thenReturn(mockPath());
            when(root.<UserStatus>get("isActive")).thenReturn(mockPath());
        }
    }

    private static final class ProjectMemberCriteriaFixtures {
        private final CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        private final CriteriaQuery<ProjectMember> query = mockCriteriaQuery();
        private final Root<ProjectMember> root = mockRoot();
        private final Path<Object> deletedAtPath = mockPath();
        private final Path<Object> projectPath = mockPath();
        private final Path<UUID> projectIdPath = mockPath();
        private final Path<Object> userPath = mockPath();
        private final Path<String> usernamePath = mockPath();
        private final Path<String> fullNamePath = mockPath();
        private final Path<String> emailPath = mockPath();
        private final Path<OffsetDateTime> joinedAtPath = mockPath();

        private ProjectMemberCriteriaFixtures() {
            when(root.<Object>get("deletedAt")).thenReturn(deletedAtPath);
            when(root.<Object>get("project")).thenReturn(projectPath);
            when(projectPath.<UUID>get("id")).thenReturn(projectIdPath);
            when(root.<Object>get("user")).thenReturn(userPath);
            when(userPath.<String>get("username")).thenReturn(usernamePath);
            when(userPath.<String>get("fullName")).thenReturn(fullNamePath);
            when(userPath.<String>get("email")).thenReturn(emailPath);
            when(root.<OffsetDateTime>get("joinedAt")).thenReturn(joinedAtPath);
        }
    }

    private static final class EmailTemplateCriteriaFixtures {
        private final CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        private final CriteriaQuery<EmailTemplate> query = mockCriteriaQuery();
        private final Root<EmailTemplate> root = mockRoot();
        private final Path<String> subjectPath = mockPath();
        private final Path<String> contentPath = mockPath();
        private final Path<EmailType> emailTypePath = mockPath();
        private final Path<Boolean> isActivePath = mockPath();
        private final Path<Object> versionPath = mockPath();
        private final Path<OffsetDateTime> createdAtPath = mockPath();
        private final Path<OffsetDateTime> updatedAtPath = mockPath();
        private final Path<Object> idPath = mockPath();

        private EmailTemplateCriteriaFixtures() {
            when(root.<String>get("subject")).thenReturn(subjectPath);
            when(root.<String>get("content")).thenReturn(contentPath);
            when(root.<EmailType>get("emailType")).thenReturn(emailTypePath);
            when(root.<Boolean>get("isActive")).thenReturn(isActivePath);
                        when((Path) root.get("id")).thenReturn((Path) idPath);
                        when((Path) idPath.get("version")).thenReturn((Path) versionPath);
            when(root.<OffsetDateTime>get("createdAt")).thenReturn(createdAtPath);
            when(root.<OffsetDateTime>get("updatedAt")).thenReturn(updatedAtPath);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> CriteriaQuery<T> mockCriteriaQuery() {
        return mock(CriteriaQuery.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> Root<T> mockRoot() {
        return mock(Root.class);
    }

    @SuppressWarnings("unchecked")
        private static <X, Y> Join<X, Y> mockJoin() {
        return mock(Join.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> Path<T> mockPath() {
        return mock(Path.class);
    }
}