package tma.sample.service.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import tma.sample.common.enums.ProjectMemberRole;
import tma.sample.common.enums.ProjectStatus;
import tma.sample.common.enums.UserRole;
import tma.sample.common.exception.BusinessException;
import tma.sample.common.exception.prooject.ProjectErrorCode;
import tma.sample.common.security.SecurityUtil;
import tma.sample.dto.project.ProjectDetailData;
import tma.sample.dto.project.ProjectSearchData;
import tma.sample.dto.project.ProjectSearchRequest;
import tma.sample.entity.ProjectMember;
import tma.sample.entity.Project;
import tma.sample.entity.User;
import tma.sample.repository.ProjectMemberRepository;
import tma.sample.repository.ProjectRepository;
import tma.sample.service.project.impl.ProjectServiceImpl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private SecurityUtil securityUtil;

    @InjectMocks
    private ProjectServiceImpl projectService;

    @Test
    void searchProjects_shouldMapDataAndPagination() {
        UUID currentUserId = UUID.randomUUID();
        ProjectSearchRequest request = new ProjectSearchRequest();
        request.setKeywords("infra");
        request.setPagination(new ProjectSearchRequest.Pagination(1, 5));
        request.setSort(new ProjectSearchRequest.Sort("createdAt", "DESC"));

        User creator = new User();
        creator.setId(UUID.randomUUID());
        creator.setFullName("Thanh Nguyen");

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Infrastructure Setup");
        project.setDescription("Prepare environments");
        project.setStatus(ProjectStatus.IN_PROGRESS);
        project.setCreatedBy(creator);

        Page<Project> page = new PageImpl<>(List.of(project), PageRequest.of(0, 5), 1);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.ADMIN);
        when(projectRepository.findAll(org.mockito.ArgumentMatchers.<Specification<Project>>any(), eq(PageRequest.of(0, 5, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")))))
                .thenReturn(page);

        ProjectSearchData result = projectService.searchProjects(request);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getName()).isEqualTo("Infrastructure Setup");
        assertThat(result.getItems().get(0).getCreatedBy().getFullname()).isEqualTo("Thanh Nguyen");
        assertThat(result.getPagination().getTotal()).isEqualTo(1);
        assertThat(result.getPagination().isHasNext()).isFalse();
    }

    @Test
    void searchProjects_shouldReturnDataForProjectManagerUser() {
        UUID currentUserId = UUID.randomUUID();
        ProjectSearchRequest request = new ProjectSearchRequest();
        request.setPagination(new ProjectSearchRequest.Pagination(1, 10));

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Core Platform");
        project.setStatus(ProjectStatus.NEW);

        Page<Project> page = new PageImpl<>(List.of(project), PageRequest.of(0, 10), 1);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(projectRepository.findAll(org.mockito.ArgumentMatchers.<Specification<Project>>any(), eq(PageRequest.of(0, 10, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")))))
                .thenReturn(page);

        ProjectSearchData result = projectService.searchProjects(request);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getName()).isEqualTo("Core Platform");
    }

    @Test
    void searchProjects_shouldThrowWhenDateRangeInvalid() {
        ProjectSearchRequest request = new ProjectSearchRequest();
        request.setFilter(new ProjectSearchRequest.Filter(
                ProjectStatus.NEW,
                OffsetDateTime.parse("2026-01-10T00:00:00Z"),
                OffsetDateTime.parse("2026-01-01T00:00:00Z")
        ));

        assertThatThrownBy(() -> projectService.searchProjects(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_DATE_RANGE);
                });
    }

    @Test
    void getProjectById_shouldReturnDataWhenCurrentUserIsAdmin() {
        UUID projectId = UUID.randomUUID();
        User creator = new User();
        creator.setId(UUID.randomUUID());
        creator.setFullName("Thanh Nguyen");

        Project project = new Project();
        project.setId(projectId);
        project.setName("Gateway Revamp");
        project.setDescription("Modernize gateway service");
        project.setStatus(ProjectStatus.IN_PROGRESS);
        project.setCreatedBy(creator);
        project.setCreatedAt(OffsetDateTime.parse("2026-04-02T10:00:00Z"));

        when(projectRepository.findByIdAndDeletedAtIsNull(projectId)).thenReturn(java.util.Optional.of(project));
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.ADMIN);
        when(projectMemberRepository.findAllByProject_IdAndDeletedAtIsNull(projectId)).thenReturn(List.of());

        ProjectDetailData result = projectService.getProjectById(projectId);

        assertThat(result.getId()).isEqualTo(projectId);
        assertThat(result.getName()).isEqualTo("Gateway Revamp");
        assertThat(result.getCreatedBy().getFullname()).isEqualTo("Thanh Nguyen");
        assertThat(result.getCreatedAt()).isEqualTo(OffsetDateTime.parse("2026-04-02T10:00:00Z"));
        assertThat(result.getMembers()).isEmpty();
    }

    @Test
    void getProjectById_shouldReturnDataWhenUserIsProjectManager() {
        UUID projectId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();
        Project project = new Project();
        project.setId(projectId);
        project.setName("Core Platform");
        project.setStatus(ProjectStatus.NEW);
        project.setCreatedAt(OffsetDateTime.parse("2026-04-01T08:30:00Z"));

        User memberUser = new User();
        memberUser.setId(currentUserId);
        memberUser.setFullName("Project Manager");

        ProjectMember member = new ProjectMember();
        member.setUser(memberUser);
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);

        when(projectRepository.findByIdAndDeletedAtIsNull(projectId)).thenReturn(java.util.Optional.of(project));
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndRoleAndDeletedAtIsNull(projectId, currentUserId, ProjectMemberRole.PROJECT_MANAGER))
                .thenReturn(true);
        when(projectMemberRepository.findAllByProject_IdAndDeletedAtIsNull(projectId)).thenReturn(List.of(member));

        ProjectDetailData result = projectService.getProjectById(projectId);

        assertThat(result.getId()).isEqualTo(projectId);
        assertThat(result.getName()).isEqualTo("Core Platform");
        assertThat(result.getMembers()).hasSize(1);
        assertThat(result.getMembers().get(0).getUserId()).isEqualTo(currentUserId);
        assertThat(result.getMembers().get(0).getFullname()).isEqualTo("Project Manager");
        assertThat(result.getMembers().get(0).getProjectRole()).isEqualTo(ProjectMemberRole.PROJECT_MANAGER);
    }

    @Test
    void getProjectById_shouldThrowWhenUserIsNotProjectManager() {
        UUID projectId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();
        Project project = new Project();
        project.setId(projectId);

        when(projectRepository.findByIdAndDeletedAtIsNull(projectId)).thenReturn(java.util.Optional.of(project));
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndRoleAndDeletedAtIsNull(projectId, currentUserId, ProjectMemberRole.PROJECT_MANAGER))
                .thenReturn(false);

        assertThatThrownBy(() -> projectService.getProjectById(projectId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED);
                });
    }
}


