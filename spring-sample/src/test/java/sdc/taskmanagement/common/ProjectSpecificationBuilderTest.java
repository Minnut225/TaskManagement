package sdc.taskmanagement.common;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import sdc.taskmanagement.dto.project.ProjectSearchRequest;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.enums.ProjectStatus;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.model.ProjectSpecificationBuilder;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProjectSpecificationBuilderTest {

    private final ProjectSpecificationBuilder projectSpecificationBuilder = new ProjectSpecificationBuilder();

    @Test
    void buildSpecification_shouldApplyBaseDeletedFilterOnlyWhenRequestIsNullAndUserIsAdmin() {
        CriteriaFixtures fixtures = new CriteriaFixtures();
        UUID currentUserId = UUID.randomUUID();

        Specification<Project> specification = projectSpecificationBuilder.buildSpecification(null, currentUserId, UserRole.ADMIN);

        assertThatCode(() -> specification.toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        verify(fixtures.root).get("deletedAt");
        verify(fixtures.criteriaBuilder).isNull(fixtures.deletedAtPath);
        verify(fixtures.query, never()).subquery(UUID.class);
    }

    @Test
    void buildSpecification_shouldRestrictToProjectManagerWhenUserIsNotAdminAndFilterIsMissing() {
        CriteriaFixtures fixtures = new CriteriaFixtures();
        UUID currentUserId = UUID.randomUUID();
        ProjectSearchRequest request = new ProjectSearchRequest("   ", null, null, null);

        Specification<Project> specification = projectSpecificationBuilder.buildSpecification(request, currentUserId, UserRole.USER);

        assertThatCode(() -> specification.toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        verify(fixtures.query).subquery(UUID.class);
        verify(fixtures.subquery).from(ProjectMember.class);
        verify(fixtures.subquery).select(fixtures.memberIdPath);
        verify(fixtures.criteriaBuilder).exists(fixtures.subquery);
        verify(fixtures.criteriaBuilder).equal(fixtures.memberRolePath, ProjectMemberRole.PROJECT_MANAGER);
        verify(fixtures.root, never()).get("name");
        verify(fixtures.root, never()).get("description");
        verify(fixtures.root, never()).get("status");
        verify(fixtures.root, never()).get("createdAt");
    }

    @Test
    void buildSpecification_shouldSkipOptionalFiltersWhenFilterFieldsAreNull() {
        CriteriaFixtures fixtures = new CriteriaFixtures();
        UUID currentUserId = UUID.randomUUID();
        ProjectSearchRequest request = new ProjectSearchRequest(null, new ProjectSearchRequest.Filter(null, null, null), null, null);

        Specification<Project> specification = projectSpecificationBuilder.buildSpecification(request, currentUserId, UserRole.USER);

        assertThatCode(() -> specification.toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        verify(fixtures.query).subquery(UUID.class);
        verify(fixtures.subquery).from(ProjectMember.class);
        verify(fixtures.subquery).select(fixtures.memberIdPath);
        verify(fixtures.criteriaBuilder).exists(fixtures.subquery);
        verify(fixtures.criteriaBuilder).equal(fixtures.memberRolePath, ProjectMemberRole.PROJECT_MANAGER);
        verify(fixtures.root, never()).get("name");
        verify(fixtures.root, never()).get("description");
        verify(fixtures.root, never()).get("status");
        verify(fixtures.root, never()).get("createdAt");
    }

    @Test
    void buildSpecification_shouldComposeKeywordStatusAndDateFiltersWhenProvided() {
        CriteriaFixtures fixtures = new CriteriaFixtures();
        UUID currentUserId = UUID.randomUUID();
        OffsetDateTime createdFrom = OffsetDateTime.parse("2026-04-09T08:00:00Z");
        OffsetDateTime createdTo = OffsetDateTime.parse("2026-04-10T08:00:00Z");
        ProjectSearchRequest request = new ProjectSearchRequest(
                " Infra ",
                new ProjectSearchRequest.Filter(ProjectStatus.IN_PROGRESS, createdFrom, createdTo),
                null,
                null
        );

        Specification<Project> specification = projectSpecificationBuilder.buildSpecification(request, currentUserId, UserRole.USER);

        assertThatCode(() -> specification.toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        verify(fixtures.root).get("deletedAt");
        verify(fixtures.criteriaBuilder).isNull(fixtures.deletedAtPath);
        verify(fixtures.query).subquery(UUID.class);
        verify(fixtures.subquery).from(ProjectMember.class);
        verify(fixtures.subquery).select(fixtures.memberIdPath);
        verify(fixtures.criteriaBuilder).exists(fixtures.subquery);
        verify(fixtures.criteriaBuilder).equal(fixtures.memberRolePath, ProjectMemberRole.PROJECT_MANAGER);
        verify(fixtures.root).get("name");
        verify(fixtures.root).get("description");
        verify(fixtures.criteriaBuilder).lower(fixtures.namePath);
        verify(fixtures.criteriaBuilder).lower(fixtures.descriptionPath);
        verify(fixtures.root).get("status");
        verify(fixtures.criteriaBuilder).equal(fixtures.statusPath, ProjectStatus.IN_PROGRESS);
        verify(fixtures.root, times(2)).get("createdAt");
        verify(fixtures.criteriaBuilder).greaterThanOrEqualTo(fixtures.createdAtPath, createdFrom);
        verify(fixtures.criteriaBuilder).lessThanOrEqualTo(fixtures.createdAtPath, createdTo);
    }

    private static final class CriteriaFixtures {
        private final CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        private final CriteriaQuery<Project> query = mockCriteriaQuery();
        private final Root<Project> root = mockRoot();
        private final Subquery<UUID> subquery = mockSubquery();
        private final Root<ProjectMember> memberRoot = mockRoot();
        private final Path<OffsetDateTime> deletedAtPath = mockPath();
        private final Path<UUID> rootIdPath = mockPath();
        private final Path<String> namePath = mockPath();
        private final Path<String> descriptionPath = mockPath();
        private final Path<ProjectStatus> statusPath = mockPath();
        private final Path<OffsetDateTime> createdAtPath = mockPath();
        private final Path<UUID> memberIdPath = mockPath();
        private final Path<Project> memberProjectPath = mockPath();
        private final Path<UUID> memberProjectIdPath = mockPath();
        private final Path<User> memberUserPath = mockPath();
        private final Path<UUID> memberUserIdPath = mockPath();
        private final Path<ProjectMemberRole> memberRolePath = mockPath();
        private final Path<OffsetDateTime> memberDeletedAtPath = mockPath();

        private CriteriaFixtures() {
            lenient().when(root.<OffsetDateTime>get("deletedAt")).thenReturn(deletedAtPath);
            lenient().when(root.<UUID>get("id")).thenReturn(rootIdPath);
            lenient().when(root.<String>get("name")).thenReturn(namePath);
            lenient().when(root.<String>get("description")).thenReturn(descriptionPath);
            lenient().when(root.<ProjectStatus>get("status")).thenReturn(statusPath);
            lenient().when(root.<OffsetDateTime>get("createdAt")).thenReturn(createdAtPath);

            lenient().when(query.subquery(UUID.class)).thenReturn(subquery);
            lenient().when(subquery.from(ProjectMember.class)).thenReturn(memberRoot);
            lenient().when(memberRoot.<UUID>get("id")).thenReturn(memberIdPath);
            lenient().when(memberRoot.<Project>get("project")).thenReturn(memberProjectPath);
            lenient().when(memberProjectPath.<UUID>get("id")).thenReturn(memberProjectIdPath);
            lenient().when(memberRoot.<User>get("user")).thenReturn(memberUserPath);
            lenient().when(memberUserPath.<UUID>get("id")).thenReturn(memberUserIdPath);
            lenient().when(memberRoot.<ProjectMemberRole>get("role")).thenReturn(memberRolePath);
            lenient().when(memberRoot.<OffsetDateTime>get("deletedAt")).thenReturn(memberDeletedAtPath);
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
    private static <T> Subquery<T> mockSubquery() {
        return mock(Subquery.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> Path<T> mockPath() {
        return mock(Path.class);
    }
}
