package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.model.ProjectMemberMapper;
import sdc.taskmanagement.model.ProjectMemberSpecificationBuilder;
import sdc.taskmanagement.model.ProjectMemberValidator;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.service.impl.ProjectMemberQueryServiceImpl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectMemberQueryServiceImplTest {

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private ProjectMemberSpecificationBuilder specificationBuilder;

    @Spy
    private ProjectMemberValidator projectMemberValidator = new ProjectMemberValidator();

    @Spy
    private ProjectMemberMapper projectMemberMapper = new ProjectMemberMapper();

    @Mock
    private ProjectAccessValidator projectAccessValidator;

    @InjectMocks
    private ProjectMemberQueryServiceImpl projectMemberService;

    @Test
    void searchMembers_shouldMapItemsAndPagination() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setUsername("john.doe");

        Project project = project(projectId);

        ProjectMember member = new ProjectMember();
        member.setId(UUID.randomUUID());
        member.setProject(project);
        member.setUser(user);
        member.setRole(ProjectMemberRole.MEMBER);
        member.setJoinedAt(OffsetDateTime.parse("2026-04-01T10:00:00Z"));

        Page<ProjectMember> page = new PageImpl<>(List.of(member), PageRequest.of(0, 10), 1);

        when(projectMemberRepository.findAll(org.mockito.ArgumentMatchers.<Specification<ProjectMember>>any(),
                eq(PageRequest.of(0, 10, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "joinedAt")))))
                .thenReturn(page);

        SearchMembersResponse response = projectMemberService.searchMembers(
                projectId,
                new SearchMembersRequest("john", null, new RequestPagination(1, 10), new Sort("joinedAt", "DESC"))
        );

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).projectId()).isEqualTo(projectId.toString());
        assertThat(response.pagination().total()).isEqualTo(1);
    }

    @Test
    void searchMembers_shouldUseDefaultPaginationAndSortWhenRequestIsNull() {
        UUID projectId = UUID.randomUUID();

        Page<ProjectMember> page = new PageImpl<>(List.of(), PageRequest.of(0, 10,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "joinedAt")), 0);

        doReturn(page).when(projectMemberRepository)
                .findAll(ArgumentMatchers.<Specification<ProjectMember>>any(), ArgumentMatchers.<Pageable>any());

        SearchMembersResponse response = projectMemberService.searchMembers(projectId, null);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(projectMemberRepository).findAll(ArgumentMatchers.<Specification<ProjectMember>>isNull(), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isZero();
        assertThat(captured.getPageSize()).isEqualTo(10);
        assertThat(captured.getSort().getOrderFor("joinedAt")).isNotNull();
        assertThat(captured.getSort().getOrderFor("joinedAt").getDirection())
                .isEqualTo(org.springframework.data.domain.Sort.Direction.DESC);

        assertThat(response.items()).isEmpty();
        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().pageSize()).isEqualTo(10);
        assertThat(response.pagination().total()).isZero();
    }

    @Test
    void searchMembers_shouldThrowWhenSortIsNull() {
        UUID projectId = UUID.randomUUID();

        Page<ProjectMember> page = new PageImpl<>(List.of(), PageRequest.of(0, 10,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "joinedAt")), 0);

        doReturn(page).when(projectMemberRepository)
                .findAll(ArgumentMatchers.<Specification<ProjectMember>>any(), ArgumentMatchers.<Pageable>any());

        SearchMembersRequest request = new SearchMembersRequest("", null, new RequestPagination(1, 10), new Sort(null, null));

        SearchMembersResponse response = projectMemberService.searchMembers(projectId, request);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(projectMemberRepository).findAll(ArgumentMatchers.<Specification<ProjectMember>>isNull(), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isZero();
        assertThat(captured.getPageSize()).isEqualTo(10);
        assertThat(captured.getSort().getOrderFor("joinedAt")).isNotNull();
        assertThat(captured.getSort().getOrderFor("joinedAt").getDirection())
                .isEqualTo(org.springframework.data.domain.Sort.Direction.DESC);

        assertThat(response.items()).isEmpty();
        assertThat(response.pagination().page()).isEqualTo(1);
        assertThat(response.pagination().pageSize()).isEqualTo(10);
        assertThat(response.pagination().total()).isZero();
    }

    @Test
    void searchMembers_shouldThrowWhenSortByInvalid() {
        UUID projectId = UUID.randomUUID();
        SearchMembersRequest request = new SearchMembersRequest(
                null,
                null,
                new RequestPagination(1, 10),
                new Sort("badField", "DESC")
        );

        Throwable thrown = catchThrowable(() -> projectMemberService.searchMembers(projectId, request));

        assertThat(thrown).isInstanceOf(BusinessException.class);
        assertThat(((BusinessException) thrown).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT);
    }

    @Test
    void searchMembers_shouldThrowWhenSortOrderInvalid() {
        UUID projectId = UUID.randomUUID();
        SearchMembersRequest request = new SearchMembersRequest(
                null,
                null,
                new RequestPagination(1, 10),
                new Sort("joinedAt", "BAD")
        );

        Throwable thrown = catchThrowable(() -> projectMemberService.searchMembers(projectId, request));

        assertThat(thrown).isInstanceOf(BusinessException.class);
        assertThat(((BusinessException) thrown).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT);
    }

    @Test
    void searchMembers_shouldSortByUsernameWhenRequested() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setUsername("john.doe");

        Project project = project(projectId);

        ProjectMember member = new ProjectMember();
        member.setId(UUID.randomUUID());
        member.setProject(project);
        member.setUser(user);
        member.setRole(ProjectMemberRole.MEMBER);
        member.setJoinedAt(OffsetDateTime.parse("2026-04-01T10:00:00Z"));

        Page<ProjectMember> page = new PageImpl<>(List.of(member), PageRequest.of(0, 10,
                org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "user.username")), 1);

        doReturn(page).when(projectMemberRepository)
                .findAll(org.mockito.ArgumentMatchers.<Specification<ProjectMember>>any(), org.mockito.ArgumentMatchers.<Pageable>any());

        SearchMembersResponse response = projectMemberService.searchMembers(projectId,
                new SearchMembersRequest(null, null, new RequestPagination(1, 10), new Sort("username", "ASC")));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(projectMemberRepository).findAll(org.mockito.ArgumentMatchers.<Specification<ProjectMember>>isNull(), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isZero();
        assertThat(captured.getPageSize()).isEqualTo(10);
        assertThat(captured.getSort().getOrderFor("user.username")).isNotNull();
        assertThat(captured.getSort().getOrderFor("user.username").getDirection())
                .isEqualTo(org.springframework.data.domain.Sort.Direction.ASC);

        assertThat(response.items()).hasSize(1);
        assertThat(response.items().get(0).userId()).isEqualTo(userId.toString());
        assertThat(response.pagination().total()).isEqualTo(1);
    }

    @Test
    void searchMembers_shouldThrowWhenProjectNotFound() {
        UUID projectId = UUID.randomUUID();

        doThrow(new BusinessException(ProjectErrorCode.PROJECT_NOT_FOUND))
                .when(projectAccessValidator).ensureProjectExists(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);

        Throwable thrown = catchThrowable(() -> projectMemberService.searchMembers(projectId, null));

        assertThat(thrown).isInstanceOf(BusinessException.class);
        assertThat(((BusinessException) thrown).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_NOT_FOUND);
    }

    @Test
    void searchMembers_shouldThrowWhenAccessDenied() {
        UUID projectId = UUID.randomUUID();

        doThrow(new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .when(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        Throwable thrown = catchThrowable(() -> projectMemberService.searchMembers(projectId, null));

        assertThat(thrown).isInstanceOf(BusinessException.class);
        assertThat(((BusinessException) thrown).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED);
    }

    private Project project(UUID projectId) {
        Project project = new Project();
        project.setId(projectId);
        return project;
    }
}
