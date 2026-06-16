package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.project.ProjectDetailData;
import sdc.taskmanagement.dto.project.ProjectSearchData;
import sdc.taskmanagement.dto.project.ProjectSearchRequest;
import sdc.taskmanagement.dto.user.UserSummary;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.ProjectStatus;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.model.ProjectMapper;
import sdc.taskmanagement.model.ProjectSpecificationBuilder;
import sdc.taskmanagement.model.ProjectValidator;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.ProjectRepository;
import sdc.taskmanagement.service.impl.ProjectQueryServiceImpl;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectQueryServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private SecurityUtil securityUtil;

    @Mock
    private ProjectAccessValidator projectAccessValidator;

    @Mock
    private ProjectMapper projectMapper;

    @Mock
    private ProjectSpecificationBuilder specificationBuilder;

    @Mock
    private ProjectValidator projectValidator;

    @InjectMocks
    private ProjectQueryServiceImpl projectQueryService;

    @Test
    void getProjectById_shouldReturnMappedDetail_whenProjectExistsAndAccessAllowed() {
        UUID projectId = UUID.randomUUID();
        Project project = project(projectId);
        ProjectMember member = projectMember(project);
        ProjectDetailData expected = new ProjectDetailData(projectId, "Project A", "Description", ProjectStatus.NEW, null, null, Collections.emptyList());

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project);
        when(projectMemberRepository.findAllByProject_IdAndDeletedAtIsNull(projectId)).thenReturn(List.of(member));
        when(projectMapper.mapDetail(project, List.of(member))).thenReturn(expected);

        ProjectDetailData result = projectQueryService.getProjectById(projectId);

        assertThat(result).isSameAs(expected);
        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
    }

    @Test
    void getProjectById_shouldThrowWhenAccessDenied() {
        UUID projectId = UUID.randomUUID();

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        doThrow(new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .when(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        assertThatThrownBy(() -> projectQueryService.getProjectById(projectId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED));
    }

    @Test
    void searchProjects_shouldUseDefaultPaginationAndSortWhenRequestIsNull() {
        UUID currentUserId = UUID.randomUUID();
        Project project = project(currentUserId);
        ResponsePagination expectedPagination = new ResponsePagination(1, 10, 1, 1, false);
        Page<Project> page = new PageImpl<>(List.of(project), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")), 1);
        ProjectSearchData.Item item = new ProjectSearchData.Item(currentUserId, "Project A", "Description", ProjectStatus.NEW, new UserSummary(currentUserId, "User A"));

        Specification<Project> specification = mock(Specification.class);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(specificationBuilder.buildSpecification(any(ProjectSearchRequest.class), eq(currentUserId), eq(UserRole.USER)))
                .thenReturn(specification);
        when(projectRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(projectMapper.mapItem(project)).thenReturn(item);

        ProjectSearchData result = projectQueryService.searchProjects(null);

        assertThat(result.items()).containsExactly(item);
        assertThat(result.pagination()).usingRecursiveComparison().isEqualTo(expectedPagination);
    }

    @Test
    void searchProjects_shouldUseDefaultSortWhenRequestSortIsNull() {
        UUID currentUserId = UUID.randomUUID();
        Project project = project(currentUserId);
        Page<Project> page = new PageImpl<>(List.of(project), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")), 1);
        ProjectSearchData.Item item = new ProjectSearchData.Item(currentUserId, "Project A", "Description", ProjectStatus.NEW, new UserSummary(currentUserId, "User A"));
        Specification<Project> specification = mock(Specification.class);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(specificationBuilder.buildSpecification(any(ProjectSearchRequest.class), eq(currentUserId), eq(UserRole.USER))).thenReturn(specification);
        when(projectRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(projectMapper.mapItem(project)).thenReturn(item);

        ProjectSearchData result = projectQueryService.searchProjects(
                new ProjectSearchRequest("infra", null, new RequestPagination(1, 10), null)
        );

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(projectRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getSort().getOrderFor("createdAt")).isNotNull();
        assertThat(captured.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.items()).containsExactly(item);
    }

    @Test
    void searchProjects_shouldUseDefaultSortWhenSortByIsNull() {
        UUID currentUserId = UUID.randomUUID();
        Project project = project(currentUserId);
        Page<Project> page = new PageImpl<>(List.of(project), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")), 1);
        ProjectSearchData.Item item = new ProjectSearchData.Item(currentUserId, "Project A", "Description", ProjectStatus.NEW, new UserSummary(currentUserId, "User A"));
        Specification<Project> specification = mock(Specification.class);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(specificationBuilder.buildSpecification(any(ProjectSearchRequest.class), eq(currentUserId), eq(UserRole.USER))).thenReturn(specification);
        when(projectRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(projectMapper.mapItem(project)).thenReturn(item);

        ProjectSearchData result = projectQueryService.searchProjects(
                new ProjectSearchRequest("infra", null, new RequestPagination(1, 10), new sdc.taskmanagement.common.response.metadata.Sort(null, "ASC"))
        );

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(projectRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getSort().getOrderFor("createdAt")).isNotNull();
        assertThat(captured.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.items()).containsExactly(item);
    }

    @Test
    void searchProjects_shouldUseDefaultSortWhenSortByIsBlank() {
        UUID currentUserId = UUID.randomUUID();
        Project project = project(currentUserId);
        Page<Project> page = new PageImpl<>(List.of(project), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")), 1);
        ProjectSearchData.Item item = new ProjectSearchData.Item(currentUserId, "Project A", "Description", ProjectStatus.NEW, new UserSummary(currentUserId, "User A"));
        Specification<Project> specification = mock(Specification.class);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(specificationBuilder.buildSpecification(any(ProjectSearchRequest.class), eq(currentUserId), eq(UserRole.USER))).thenReturn(specification);
        when(projectRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(projectMapper.mapItem(project)).thenReturn(item);

        ProjectSearchData result = projectQueryService.searchProjects(
                new ProjectSearchRequest("infra", null, new RequestPagination(1, 10), new sdc.taskmanagement.common.response.metadata.Sort("   ", "ASC"))
        );

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(projectRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getSort().getOrderFor("createdAt")).isNotNull();
        assertThat(captured.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.items()).containsExactly(item);
    }

    @Test
    void searchProjects_shouldUseDefaultSortOrderWhenSortOrderIsNull() {
        UUID currentUserId = UUID.randomUUID();
        Project project = project(currentUserId);
        Page<Project> page = new PageImpl<>(List.of(project), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "name")), 1);
        ProjectSearchData.Item item = new ProjectSearchData.Item(currentUserId, "Project A", "Description", ProjectStatus.NEW, new UserSummary(currentUserId, "User A"));
        Specification<Project> specification = mock(Specification.class);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(specificationBuilder.buildSpecification(any(ProjectSearchRequest.class), eq(currentUserId), eq(UserRole.USER))).thenReturn(specification);
        when(projectRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(projectMapper.mapItem(project)).thenReturn(item);

        ProjectSearchData result = projectQueryService.searchProjects(
                new ProjectSearchRequest("infra", null, new RequestPagination(1, 10), new sdc.taskmanagement.common.response.metadata.Sort("name", null))
        );

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(projectRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getSort().getOrderFor("name")).isNotNull();
        assertThat(captured.getSort().getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.items()).containsExactly(item);
    }

    @Test
    void searchProjects_shouldThrowWhenPageSizeIsInvalid() {
        ProjectSearchRequest request = new ProjectSearchRequest(
                null,
                null,
                new RequestPagination(1, 0),
                null
        );

        assertThatThrownBy(() -> projectQueryService.searchProjects(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));
    }

    @Test
    void getProjectById_shouldThrowWhenProjectNotFound() {
        UUID projectId = UUID.randomUUID();

        doThrow(new BusinessException(ProjectErrorCode.PROJECT_NOT_FOUND))
                .when(projectAccessValidator).getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);

        assertThatThrownBy(() -> projectQueryService.getProjectById(projectId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_NOT_FOUND));
    }

    @Test
    void searchProjects_shouldBuildSortWhenSortByNameAsc() {
        UUID currentUserId = UUID.randomUUID();
        Project project = project(currentUserId);
        ProjectSearchRequest request = new ProjectSearchRequest(
                "infra",
                null,
                new RequestPagination(2, 5),
                new sdc.taskmanagement.common.response.metadata.Sort("name", "ASC")
        );
        Page<Project> page = new PageImpl<>(List.of(project), PageRequest.of(1, 5, Sort.by(Sort.Direction.ASC, "name")), 6);
        ProjectSearchData.Item item = new ProjectSearchData.Item(currentUserId, "Project A", "Description", ProjectStatus.NEW, new UserSummary(currentUserId, "User A"));

        Specification<Project> specification = mock(Specification.class);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.ADMIN);
        when(specificationBuilder.buildSpecification(request, currentUserId, UserRole.ADMIN)).thenReturn(specification);
        when(projectRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(projectMapper.mapItem(project)).thenReturn(item);

        ProjectSearchData result = projectQueryService.searchProjects(request);

        assertThat(result.items()).containsExactly(item);
        assertThat(result.pagination().page()).isEqualTo(2);
        assertThat(result.pagination().pageSize()).isEqualTo(5);
        assertThat(result.pagination().total()).isEqualTo(6);
    }

    @Test
    void searchProjects_shouldThrowWhenPageIsInvalid() {
        ProjectSearchRequest request = new ProjectSearchRequest(
                null,
                null,
                new RequestPagination(0, 10),
                null
        );

        assertThatThrownBy(() -> projectQueryService.searchProjects(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));
    }

    @Test
    void searchProjects_shouldThrowWhenSortByInvalid() {
        ProjectSearchRequest request = new ProjectSearchRequest(
                null,
                null,
                new RequestPagination(1, 10),
                new sdc.taskmanagement.common.response.metadata.Sort("badField", "DESC")
        );

        assertThatThrownBy(() -> projectQueryService.searchProjects(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));
    }

    @Test
    void searchProjects_shouldThrowWhenSortOrderInvalid() {
        ProjectSearchRequest request = new ProjectSearchRequest(
                null,
                null,
                new RequestPagination(1, 10),
                new sdc.taskmanagement.common.response.metadata.Sort("name", "BAD")
        );

        assertThatThrownBy(() -> projectQueryService.searchProjects(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));
    }

    private Project project(UUID projectId) {
        Project project = new Project();
        project.setId(projectId);
        project.setName("Project A");
        project.setDescription("Description");
        project.setStatus(ProjectStatus.NEW);
        return project;
    }

    private ProjectMember projectMember(Project project) {
        ProjectMember member = new ProjectMember();
        member.setProject(project);
        return member;
    }
}
