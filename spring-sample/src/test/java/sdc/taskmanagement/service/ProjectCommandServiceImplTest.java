package sdc.taskmanagement.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import sdc.taskmanagement.common.aop.AnnouncementContextHolder;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.project.ProjectCreateData;
import sdc.taskmanagement.dto.project.ProjectCreateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateData;
import sdc.taskmanagement.dto.project.ProjectUpdateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusData;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusRequest;
import sdc.taskmanagement.dto.user.UserSummary;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.ProjectStatus;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.model.ProjectMapper;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.ProjectRepository;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.impl.ProjectCommandServiceImpl;

import java.sql.SQLException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MockitoExtension.class)
class ProjectCommandServiceImplTest {

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SecurityUtil securityUtil;
    @Mock
    private ProjectAccessValidator projectAccessValidator;
    @Mock
    private AnnouncementContextHolder announcementContextHolder;
    @Mock
    private ProjectMapper projectMapper;

    private ProjectCommandServiceImpl projectCommandService;

    private UUID currentUserId;
    private UUID projectId;
    private User currentUser;
    private Project project;
    private ProjectCreateRequest createRequest;
    private ProjectUpdateRequest updateRequest;
    private ProjectUpdateStatusRequest statusRequest;
    private ProjectCreateData createData;
    private ProjectUpdateData updateData;
    private ProjectMember projectMember;
    private UserSummary currentUserSummary;

    @BeforeEach
    void setUp() {
        projectCommandService = new ProjectCommandServiceImpl(
                projectRepository,
                projectMemberRepository,
                userRepository,
                securityUtil,
                projectAccessValidator,
                announcementContextHolder,
                projectMapper
        );

        currentUserId = UUID.randomUUID();
        projectId = UUID.randomUUID();
        currentUser = User.builder().id(currentUserId).fullName("Test User").build();
        project = Project.builder().id(projectId).name("Project X").status(ProjectStatus.NEW).createdBy(currentUser).build();
        createRequest = new ProjectCreateRequest("Project X", "Description", null);
        updateRequest = new ProjectUpdateRequest("Project Y", "Updated Desc", ProjectStatus.IN_PROGRESS);
        statusRequest = new ProjectUpdateStatusRequest(ProjectStatus.IN_PROGRESS);
        currentUserSummary = new UserSummary(currentUserId, "Test User");
        createData = new ProjectCreateData(projectId, "Project X", "Description", ProjectStatus.NEW, currentUserSummary);
        updateData = new ProjectUpdateData(projectId, "Project Y", "Updated Desc", ProjectStatus.IN_PROGRESS, currentUserSummary, currentUserSummary);
        projectMember = ProjectMember.builder().project(project).user(currentUser).build();
    }

    @Test
    void createProject_ShouldSucceed_WhenValidRequest() {
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(projectRepository.existsByNameAndCreatedByAndDeletedAtIsNull(createRequest.name(), currentUser)).thenReturn(false);
        project.setDescription(createRequest.description());
        when(projectMapper.toProjectEntity(createRequest, currentUser)).thenReturn(project);
        when(projectRepository.saveAndFlush(project)).thenReturn(project);
        when(projectMapper.toProjectMember(project, currentUser)).thenReturn(projectMember);
        when(projectMapper.mapCreateData(project)).thenReturn(createData);

        ProjectCreateData result = projectCommandService.createProject(createRequest);

        assertThat(result).isEqualTo(createData);
        verify(securityUtil).getCurrentUserIdFromToken();
        verify(userRepository).findById(currentUserId);
        verify(projectRepository).existsByNameAndCreatedByAndDeletedAtIsNull(createRequest.name(), currentUser);
        verify(projectMapper).toProjectEntity(createRequest, currentUser);
        verify(projectRepository).saveAndFlush(project);
        verify(projectMemberRepository).saveAndFlush(projectMember);
        verify(projectMapper).mapCreateData(project);

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_CREATED);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.actorId()).isEqualTo(currentUserId);
        assertThat(context.actorName()).isEqualTo("Test User");
        assertThat(context.projectName()).isEqualTo("Project X");
        assertThat(context.oldStatus()).isNull();
        assertThat(context.newStatus()).isEqualTo(ProjectStatus.NEW);
        assertThat(context.oldData()).isNull();
        assertThat(context.newData()).containsEntry("name", "Project X").containsEntry("description", "Description").containsEntry("status", "NEW");
        assertThat(context.description()).contains("created project").contains("Project X");
    }

    @Test
    void createProject_ShouldThrowBusinessException_WhenDuplicateName() {
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(projectRepository.existsByNameAndCreatedByAndDeletedAtIsNull(createRequest.name(), currentUser)).thenReturn(true);

        assertThatThrownBy(() -> projectCommandService.createProject(createRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_DUPLICATE_NAME);

        verify(securityUtil).getCurrentUserIdFromToken();
        verify(userRepository).findById(currentUserId);
        verify(projectRepository).existsByNameAndCreatedByAndDeletedAtIsNull(createRequest.name(), currentUser);
        verify(projectRepository, never()).saveAndFlush(any());
        verifyNoInteractions(projectMemberRepository, projectMapper);
    }

    @Test
    void createProject_ShouldThrowBusinessException_WhenCurrentUserNotFound() {
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectCommandService.createProject(createRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(UserErrorCode.NOT_FOUND);

        verify(projectRepository, never()).existsByNameAndCreatedByAndDeletedAtIsNull(any(), any());
        verify(projectRepository, never()).saveAndFlush(any());
    }

    @Test
    void createProject_ShouldMapDataIntegrityViolationToDuplicateName_WhenConstraintViolationContainsName() {
        when(projectRepository.existsByNameAndCreatedByAndDeletedAtIsNull(createRequest.name(), currentUser)).thenReturn(false);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(projectMapper.toProjectEntity(createRequest, currentUser)).thenReturn(project);
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "Duplicate entry 'Project X' for key 'name'",
                new SQLException("Duplicate entry 'Project X' for key 'name'")
        );
        when(projectRepository.saveAndFlush(project)).thenThrow(ex);

        assertThatThrownBy(() -> projectCommandService.createProject(createRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(err -> ((BusinessException) err).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_DUPLICATE_NAME);

        verify(projectMemberRepository, never()).saveAndFlush(any());
    }

    @Test
    void createProject_ShouldMapDataIntegrityViolationToInvalidInput_WhenConstraintViolationIsUnrecognized() {
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(projectRepository.existsByNameAndCreatedByAndDeletedAtIsNull(createRequest.name(), currentUser)).thenReturn(false);
        when(projectMapper.toProjectEntity(createRequest, currentUser)).thenReturn(project);
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "Column 'status' cannot be null",
                new SQLException("Column 'status' cannot be null")
        );
        when(projectRepository.saveAndFlush(project)).thenThrow(ex);

        assertThatThrownBy(() -> projectCommandService.createProject(createRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(err -> ((BusinessException) err).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT);
    }

    @Test
    void createProject_ShouldMapDataIntegrityViolationToInvalidInput_WhenConstraintViolationMessageIsNull() {
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(projectRepository.existsByNameAndCreatedByAndDeletedAtIsNull(createRequest.name(), currentUser)).thenReturn(false);
        when(projectMapper.toProjectEntity(createRequest, currentUser)).thenReturn(project);
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "Constraint violation",
                new SQLException((String) null)
        );
        when(projectRepository.saveAndFlush(project)).thenThrow(ex);

        assertThatThrownBy(() -> projectCommandService.createProject(createRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(err -> ((BusinessException) err).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT);

        verify(projectMemberRepository, never()).saveAndFlush(any());
    }

    @Test
    void createProject_ShouldMapDataIntegrityViolationToDuplicateName_WhenMemberSaveFails() {
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(projectRepository.existsByNameAndCreatedByAndDeletedAtIsNull(createRequest.name(), currentUser)).thenReturn(false);
        when(projectMapper.toProjectEntity(createRequest, currentUser)).thenReturn(project);
        when(projectRepository.saveAndFlush(project)).thenReturn(project);
        when(projectMapper.toProjectMember(project, currentUser)).thenReturn(projectMember);
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "Duplicate entry 'Project X' for key 'name'",
                new SQLException("Duplicate entry 'Project X' for key 'name'")
        );
        when(projectMemberRepository.saveAndFlush(projectMember)).thenThrow(ex);

        assertThatThrownBy(() -> projectCommandService.createProject(createRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(err -> ((BusinessException) err).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_DUPLICATE_NAME);

        verify(announcementContextHolder, never()).set(any());
    }

    @Test
    void updateProject_ShouldSucceed_WhenValidRequest() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.existsByNameAndIdNotAndDeletedAtIsNull(updateRequest.name(), projectId))
                .thenReturn(false);
        doAnswer(invocation -> {
            Project target = invocation.getArgument(0);
            ProjectUpdateRequest request = invocation.getArgument(1);
            target.setName(request.name());
            target.setDescription(request.description());
            target.setStatus(request.status());
            return null;
        }).when(projectMapper).updateProjectEntity(project, updateRequest);
        when(projectRepository.saveAndFlush(project)).thenReturn(project);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(projectMapper.mapUpdateData(project, currentUser)).thenReturn(updateData);

        ProjectUpdateData result = projectCommandService.updateProject(projectId, updateRequest);

        assertThat(result).isEqualTo(updateData);
        verify(projectAccessValidator).getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        verify(projectRepository).existsByNameAndIdNotAndDeletedAtIsNull(updateRequest.name(), projectId);
        verify(projectMapper).updateProjectEntity(project, updateRequest);
        verify(projectRepository).saveAndFlush(project);
        verify(securityUtil).getCurrentUserIdFromToken();
        verify(userRepository).findById(currentUserId);
        verify(projectMapper).mapUpdateData(project, currentUser);

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_UPDATED);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.actorId()).isEqualTo(currentUserId);
        assertThat(context.actorName()).isEqualTo("Test User");
        assertThat(context.projectName()).isEqualTo("Project Y");
        assertThat(context.oldStatus()).isEqualTo(ProjectStatus.NEW);
        assertThat(context.newStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
        assertThat(context.oldData()).containsEntry("name", "Project X").containsEntry("status", "NEW");
        assertThat(context.newData()).containsEntry("name", "Project Y").containsEntry("description", "Updated Desc").containsEntry("status", "IN_PROGRESS");
        assertThat(context.description()).contains("updated project").contains("Project X").contains("Project Y");
    }

    @Test
    void updateProject_ShouldThrowBusinessException_WhenProjectNotFound() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenThrow(new BusinessException(ProjectErrorCode.PROJECT_NOT_FOUND));

        assertThatThrownBy(() -> projectCommandService.updateProject(projectId, updateRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_NOT_FOUND);

        verify(projectAccessValidator, never()).verifyProjectManagerOrAdminAccess(any(), any());
        verifyNoInteractions(projectRepository);
    }

    @Test
    void updateProject_ShouldThrowBusinessException_WhenAccessDenied() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doThrow(new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        assertThatThrownBy(() -> projectCommandService.updateProject(projectId, updateRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED);

        verifyNoInteractions(projectRepository);
    }

    @Test
    void updateProject_ShouldThrowBusinessException_WhenDuplicateNameWithDifferentId() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.existsByNameAndIdNotAndDeletedAtIsNull(updateRequest.name(), projectId))
                .thenReturn(true);

        assertThatThrownBy(() -> projectCommandService.updateProject(projectId, updateRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_DUPLICATE_NAME);

        verify(projectRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateProject_ShouldMapDataIntegrityViolationToDuplicateName() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.existsByNameAndIdNotAndDeletedAtIsNull(updateRequest.name(), projectId))
                .thenReturn(false);
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "Duplicate entry 'Project Y' for key 'name'",
                new SQLException("Duplicate entry 'Project Y' for key 'name'")
        );
        when(projectRepository.saveAndFlush(project)).thenThrow(ex);

        assertThatThrownBy(() -> projectCommandService.updateProject(projectId, updateRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(err -> ((BusinessException) err).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_DUPLICATE_NAME);
    }

    @Test
    void updateProject_ShouldMapDataIntegrityViolationToInvalidInput() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.existsByNameAndIdNotAndDeletedAtIsNull(updateRequest.name(), projectId))
                .thenReturn(false);
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "Column 'status' cannot be null",
                new SQLException("Column 'status' cannot be null")
        );
        when(projectRepository.saveAndFlush(project)).thenThrow(ex);

        assertThatThrownBy(() -> projectCommandService.updateProject(projectId, updateRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(err -> ((BusinessException) err).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT);
    }

    @Test
    void updateProject_ShouldThrowBusinessException_WhenCurrentUserNotFound() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.existsByNameAndIdNotAndDeletedAtIsNull(updateRequest.name(), projectId))
                .thenReturn(false);
        when(projectRepository.saveAndFlush(project)).thenReturn(project);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectCommandService.updateProject(projectId, updateRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(UserErrorCode.NOT_FOUND);
    }

    // ==================== updateProjectStatus ====================
    @Test
    void updateProjectStatus_ShouldSucceed_WhenValidRequest() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.saveAndFlush(project)).thenReturn(project);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));

        ProjectUpdateStatusData result = projectCommandService.updateProjectStatus(projectId, statusRequest);

        assertThat(result.projectId()).isEqualTo(projectId);
        assertThat(result.status()).isEqualTo(statusRequest.status());

        ArgumentCaptor<Project> projectCaptor = ArgumentCaptor.forClass(Project.class);
        verify(projectRepository).saveAndFlush(projectCaptor.capture());
        Project savedProject = projectCaptor.getValue();
        assertThat(savedProject.getStatus()).isEqualTo(statusRequest.status());
        assertThat(savedProject.getUpdatedAt()).isNotNull();

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_STATUS_CHANGED);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.actorId()).isEqualTo(currentUserId);
        assertThat(context.actorName()).isEqualTo("Test User");
        assertThat(context.projectName()).isEqualTo("Project X");
        assertThat(context.oldStatus()).isEqualTo(ProjectStatus.NEW);
        assertThat(context.newStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
        assertThat(context.oldData()).containsEntry("status", "NEW");
        assertThat(context.newData()).containsEntry("status", "IN_PROGRESS");
        assertThat(context.description()).contains("changed project status").contains("Project X");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("projectStatusAnnouncementFallbackCases")
    void updateProjectStatus_ShouldResolveAnnouncementContextFallbacks(
            String caseName,
            boolean actorPresent,
            String fullName,
            String email,
            String username,
            String expectedActorName
    ) {
        Project fallbackProject = Project.builder()
                .id(projectId)
                .name("   ")
                .status(null)
                .createdBy(currentUser)
                .build();

        User fallbackActor = actorPresent
                ? User.builder()
                .id(currentUserId)
                .fullName(fullName)
                .email(email)
                .username(username)
                .build()
                : null;

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(fallbackProject);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.saveAndFlush(fallbackProject)).thenReturn(fallbackProject);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId))
                .thenReturn(actorPresent ? Optional.of(fallbackActor) : Optional.empty());

        ProjectUpdateStatusData result = projectCommandService.updateProjectStatus(projectId, statusRequest);

        assertThat(result.projectId()).isEqualTo(projectId);
        assertThat(result.status()).isEqualTo(statusRequest.status());

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_STATUS_CHANGED);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.actorId()).isEqualTo(currentUserId);
        assertThat(context.actorName()).isEqualTo(expectedActorName);
        assertThat(context.projectName()).isEqualTo("project");
        assertThat(context.oldStatus()).isNull();
        assertThat(context.newStatus()).isEqualTo(ProjectStatus.IN_PROGRESS);
        assertThat(context.oldData()).isNull();
        assertThat(context.newData()).containsEntry("status", ProjectStatus.IN_PROGRESS.name());
        assertThat(context.description()).contains("project").contains("IN_PROGRESS");
    }

        @Test
        void updateProjectStatus_ShouldAllowNullStatusInAnnouncementContext() {
                ProjectUpdateStatusRequest nullStatusRequest = new ProjectUpdateStatusRequest(null);

                when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                                .thenReturn(project);
                doNothing().when(projectAccessValidator)
                                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
                when(projectRepository.saveAndFlush(project)).thenReturn(project);
                when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
                when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));

                ProjectUpdateStatusData result = projectCommandService.updateProjectStatus(projectId, nullStatusRequest);

                assertThat(result.projectId()).isEqualTo(projectId);
                assertThat(result.status()).isNull();

                ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
                verify(announcementContextHolder).set(contextCaptor.capture());
                AnnouncementContext context = contextCaptor.getValue();
                assertThat(context.newStatus()).isNull();
                assertThat(context.newData()).isNull();
        }

    static Stream<Arguments> projectStatusAnnouncementFallbackCases() {
        return Stream.of(
                Arguments.of("email fallback", true, "", "member@example.com", "", "member@example.com"),
                Arguments.of("username fallback", true, "", "", "member_username", "member_username"),
                Arguments.of("blank fields fallback", true, "   ", "   ", "   ", "A member"),
                Arguments.of("null actor fallback", false, null, null, null, "A member")
        );
    }

        @Test
        void resolveProjectName_ShouldReturnDefaultWhenProjectIsNull() throws Exception {
                Method method = ProjectCommandServiceImpl.class.getDeclaredMethod("resolveProjectName", Project.class);
                method.setAccessible(true);

                String resolvedName = (String) method.invoke(projectCommandService, new Object[]{null});

                assertThat(resolvedName).isEqualTo("project");
        }

        @Test
        void resolveProjectName_ShouldReturnDefaultWhenProjectNameIsNull() throws Exception {
                Method method = ProjectCommandServiceImpl.class.getDeclaredMethod("resolveProjectName", Project.class);
                method.setAccessible(true);

                Project unnamedProject = Project.builder()
                                .id(projectId)
                                .name(null)
                                .status(ProjectStatus.NEW)
                                .build();

                String resolvedName = (String) method.invoke(projectCommandService, unnamedProject);

                assertThat(resolvedName).isEqualTo("project");
        }

        @Test
        void resolveActorName_ShouldReturnDefaultWhenActorFieldsAreNull() throws Exception {
                Method method = ProjectCommandServiceImpl.class.getDeclaredMethod("resolveActorName", User.class);
                method.setAccessible(true);

                User actor = User.builder()
                                .id(currentUserId)
                                .fullName(null)
                                .email(null)
                                .username(null)
                                .build();

                String resolvedName = (String) method.invoke(projectCommandService, actor);

                assertThat(resolvedName).isEqualTo("A member");
        }

    @Test
    void updateProjectStatus_ShouldThrowBusinessException_WhenProjectNotFound() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenThrow(new BusinessException(ProjectErrorCode.PROJECT_NOT_FOUND));

        assertThatThrownBy(() -> projectCommandService.updateProjectStatus(projectId, statusRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_NOT_FOUND);
    }

    @Test
    void updateProjectStatus_ShouldThrowBusinessException_WhenAccessDenied() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doThrow(new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        assertThatThrownBy(() -> projectCommandService.updateProjectStatus(projectId, statusRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED);

        verifyNoInteractions(projectRepository);
    }

    @Test
    void updateProjectStatus_ShouldMapDataIntegrityViolation() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Invalid status");
        when(projectRepository.saveAndFlush(project)).thenThrow(ex);

        assertThatThrownBy(() -> projectCommandService.updateProjectStatus(projectId, statusRequest))
                .isInstanceOf(BusinessException.class)
                .extracting(err -> ((BusinessException) err).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT);
    }

    // ==================== deleteProject ====================
    @Test
    void deleteProject_ShouldSoftDelete_WhenValidRequest() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.saveAndFlush(project)).thenReturn(project);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));

        projectCommandService.deleteProject(projectId);

        ArgumentCaptor<Project> projectCaptor = ArgumentCaptor.forClass(Project.class);
        verify(projectRepository).saveAndFlush(projectCaptor.capture());
        Project savedProject = projectCaptor.getValue();
        assertThat(savedProject.getDeletedAt()).isNotNull();
        verify(projectAccessValidator).getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_DELETED);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.actorId()).isEqualTo(currentUserId);
        assertThat(context.actorName()).isEqualTo("Test User");
        assertThat(context.projectName()).isEqualTo("Project X");
        assertThat(context.oldStatus()).isEqualTo(ProjectStatus.NEW);
        assertThat(context.newStatus()).isNull();
        assertThat(context.oldData()).containsEntry("name", "Project X").containsEntry("status", "NEW");
        assertThat(context.newData()).isNull();
        assertThat(context.description()).contains("deleted project").contains("Project X");
    }

    @Test
    void deleteProject_ShouldThrowBusinessException_WhenProjectNotFound() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenThrow(new BusinessException(ProjectErrorCode.PROJECT_NOT_FOUND));

        assertThatThrownBy(() -> projectCommandService.deleteProject(projectId))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_NOT_FOUND);
    }

    @Test
    void deleteProject_ShouldThrowBusinessException_WhenAccessDenied() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doThrow(new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        assertThatThrownBy(() -> projectCommandService.deleteProject(projectId))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED);

        verifyNoInteractions(projectRepository);
    }

    @Test
    void deleteProject_ShouldThrowBusinessException_WhenCurrentUserNotFoundAfterSoftDelete() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        when(projectRepository.saveAndFlush(project)).thenReturn(project);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectCommandService.deleteProject(projectId))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(UserErrorCode.NOT_FOUND);

        verify(announcementContextHolder, never()).set(any());
    }

    @Test
    void buildProjectSnapshot_ShouldTrimAndIncludeOnlyPopulatedValues() throws Exception {
        Method method = ProjectCommandServiceImpl.class.getDeclaredMethod(
                "buildProjectSnapshot",
                String.class,
                String.class,
                ProjectStatus.class
        );
        method.setAccessible(true);

        @SuppressWarnings("unchecked")
        Map<String, Object> snapshot = (Map<String, Object>) method.invoke(
                projectCommandService,
                "  Project Z  ",
                "  Updated description  ",
                ProjectStatus.IN_PROGRESS
        );

        assertThat(snapshot).containsEntry("name", "Project Z")
                .containsEntry("description", "Updated description")
                .containsEntry("status", "IN_PROGRESS");
    }

    @Test
    void buildProjectSnapshot_ShouldReturnEmptyMapWhenValuesAreBlankOrNull() throws Exception {
        Method method = ProjectCommandServiceImpl.class.getDeclaredMethod(
                "buildProjectSnapshot",
                String.class,
                String.class,
                ProjectStatus.class
        );
        method.setAccessible(true);

        @SuppressWarnings("unchecked")
        Map<String, Object> snapshot = (Map<String, Object>) method.invoke(
                projectCommandService,
                "   ",
                null,
                null
        );

        assertThat(snapshot).isEmpty();
    }

        @Test
        void buildProjectSnapshot_ShouldSkipNullNameAndBlankDescription() throws Exception {
                Method method = ProjectCommandServiceImpl.class.getDeclaredMethod(
                                "buildProjectSnapshot",
                                String.class,
                                String.class,
                                ProjectStatus.class
                );
                method.setAccessible(true);

                @SuppressWarnings("unchecked")
                Map<String, Object> snapshot = (Map<String, Object>) method.invoke(
                                projectCommandService,
                                null,
                                "   ",
                                null
                );

                assertThat(snapshot).isEmpty();
        }

    @Test
    void deleteProject_ShouldMapDataIntegrityViolation() {
        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .thenReturn(project);
        doNothing().when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Constraint violation");
        when(projectRepository.saveAndFlush(project)).thenThrow(ex);

        assertThatThrownBy(() -> projectCommandService.deleteProject(projectId))
                .isInstanceOf(BusinessException.class)
                .extracting(err -> ((BusinessException) err).getErrorCode())
                .isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT);
    }
}
