package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.aop.AnnouncementContextHolder;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.member.AddProjectMemberRequest;
import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.RemoveMemberRequest;
import sdc.taskmanagement.dto.member.UpdateMemberRoleRequest;
import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.CommonErrorCode;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.model.ProjectMemberMapper;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.impl.ProjectMemberCommandServiceImpl;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectMemberCommandServiceImplTest {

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
    private NotificationService notificationService;

    @Spy
    private ProjectMemberMapper projectMemberMapper = new ProjectMemberMapper();

    @InjectMocks
    private ProjectMemberCommandServiceImpl projectMemberService;

    @Test
    void addProjectMember_shouldReturnDataWhenValid() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setEmail("member@example.com");

        Project project = project(projectId);
        project.setName("Website Revamp");
        project.setCreatedBy(user("manager@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project);
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(false);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> {
            ProjectMember member = invocation.getArgument(0);
            member.setId(UUID.randomUUID());
            return member;
        });
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);

        ProjectMemberData data = projectMemberService.addProjectMember(projectId, new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER));

        assertThat(data.projectId()).isEqualTo(projectId);
        assertThat(data.userId()).isEqualTo(userId);
        assertThat(data.role()).isEqualTo(ProjectMemberRole.MEMBER);

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        SendEmailRequest sentRequest = requestCaptor.getValue();
        assertThat(sentRequest.emailType()).isEqualTo(EmailType.PROJECT_INVITE);
        assertThat(sentRequest.recipients()).containsExactly("member@example.com");
        assertThat(sentRequest.payload()).containsKeys("recipientName", "fullname", "projectName", "role", "projectUrl");

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_MEMBER_ADDED);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.actorId()).isEqualTo(actorId);
        assertThat(context.projectName()).isEqualTo("Website Revamp");
        assertThat(context.oldData()).isNull();
        assertThat(context.newData()).containsEntry("email", "member@example.com").containsEntry("role", "MEMBER");
        assertThat(context.description()).contains("joined project").contains("Website Revamp");
    }

    @Test
    void addProjectMember_shouldThrowWhenRequestIsNull() {
        UUID projectId = UUID.randomUUID();

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectId, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void addProjectMember_shouldThrowWhenUserIdMissing() {
        UUID projectId = UUID.randomUUID();

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));

        AddProjectMemberRequest request = new AddProjectMemberRequest(null, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void addProjectMember_shouldThrowWhenRoleMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));

        AddProjectMemberRequest request = new AddProjectMemberRequest(userId, null);

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void addProjectMember_shouldThrowWhenInvitedUserNotFound() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        AddProjectMemberRequest request = new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(UserErrorCode.NOT_FOUND));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void addProjectMember_shouldThrowWhenAccessDenied() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        doThrow(new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .when(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        AddProjectMemberRequest request = new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void addProjectMember_shouldWrapSecurityLoaderFailureAsUnauthorized() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setEmail("member@example.com");

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(false);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> {
            ProjectMember member = invocation.getArgument(0);
            member.setId(UUID.randomUUID());
            return member;
        });
        when(securityUtil.getCurrentUserIdFromToken()).thenThrow(new RuntimeException("invalid security"));

        AddProjectMemberRequest request = new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(CommonErrorCode.UNAUTHORIZED));

        verify(notificationService, never()).sendEmail(any());
    }

    @Test
    void addProjectMember_shouldThrowWhenProjectMemberAlreadyExists() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setEmail("member@example.com");

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(true);

        AddProjectMemberRequest request = new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_ALREADY_EXISTS));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
        verify(notificationService, never()).sendEmail(any());
    }

    @Test
    void addProjectMember_shouldThrowWhenInvitedUserEmailMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setEmail(null);

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(false);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> {
            ProjectMember member = invocation.getArgument(0);
            member.setId(UUID.randomUUID());
            return member;
        });
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        AddProjectMemberRequest request = new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.addProjectMember(projectId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));

        verify(notificationService, never()).sendEmail(any());
    }

    @Test
    void addProjectMember_shouldFallbackToDefaultValuesWhenProjectInfoIsMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setEmail("member@example.com");

        Project project = project(projectId);
        project.setName(null);
        project.setCreatedBy(null);

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project);
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(false);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> {
            ProjectMember member = invocation.getArgument(0);
            member.setId(UUID.randomUUID());
            return member;
        });
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        projectMemberService.addProjectMember(projectId, new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER));

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().payload()).containsEntry("projectName", "project");
        assertThat(requestCaptor.getValue().payload()).containsEntry("fullname", "Project Manager");
    }

    @Test
    void updateMemberRole_shouldReturnDataWhenValid() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        Project project = project(projectId);
        project.setName("Website Revamp");
        member.setProject(project);

        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectMemberData data = projectMemberService.updateMemberRole(projectId, userId, new UpdateMemberRoleRequest(ProjectMemberRole.PROJECT_MANAGER));

        assertThat(data.role()).isEqualTo(ProjectMemberRole.PROJECT_MANAGER);
        verify(projectMemberRepository).saveAndFlush(member);

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_MEMBER_ROLE_CHANGED);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.projectName()).isEqualTo("Website Revamp");
        assertThat(context.oldData()).containsEntry("role", "MEMBER");
        assertThat(context.newData()).containsEntry("role", "PROJECT_MANAGER");
        assertThat(context.description()).contains("changed role").contains("PROJECT_MANAGER");
    }

    @Test
    void updateMemberRole_shouldThrowWhenAccessDenied() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        doThrow(new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .when(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        UpdateMemberRoleRequest request = new UpdateMemberRoleRequest(ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.updateMemberRole(projectId, userId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void updateMemberRole_shouldAllowDemotionWhenMultipleManagersExist() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);

        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER)).thenReturn(2L);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectMemberData data = projectMemberService.updateMemberRole(projectId, userId, new UpdateMemberRoleRequest(ProjectMemberRole.MEMBER));

        assertThat(data.role()).isEqualTo(ProjectMemberRole.MEMBER);
        verify(projectMemberRepository).saveAndFlush(member);
    }

    @Test
    void updateMemberRole_shouldThrowWhenRequestRoleIsNull() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        UpdateMemberRoleRequest request = new UpdateMemberRoleRequest(null);

        assertThatThrownBy(() -> projectMemberService.updateMemberRole(projectId, userId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void updateMemberRole_shouldThrowWhenRequestIsNull() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> projectMemberService.updateMemberRole(projectId, userId, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void updateMemberRole_shouldAllowKeepingManagerRoleWhenAlreadyManager() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);

        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectMemberData data = projectMemberService.updateMemberRole(projectId, userId, new UpdateMemberRoleRequest(ProjectMemberRole.PROJECT_MANAGER));

        assertThat(data.role()).isEqualTo(ProjectMemberRole.PROJECT_MANAGER);
        verify(projectMemberRepository).saveAndFlush(member);
    }

    @Test
    void updateMemberRole_shouldThrowWhenMemberNotFound() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.empty());

        UpdateMemberRoleRequest request = new UpdateMemberRoleRequest(ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.updateMemberRole(projectId, userId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void updateMemberRole_shouldThrowWhenLastManagerDemoted() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);

        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER)).thenReturn(1L);

        UpdateMemberRoleRequest request = new UpdateMemberRoleRequest(ProjectMemberRole.MEMBER);

        assertThatThrownBy(() -> projectMemberService.updateMemberRole(projectId, userId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void addProjectMember_shouldUseUsernameWhenFullNameMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setUsername("memberuser");
        invitedUser.setEmail("member@example.com");

        User creator = new User();
        creator.setEmail("manager@example.com");

        Project project = project(projectId);
        project.setName("Website Revamp");
        project.setCreatedBy(creator);

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project);
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(false);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> {
            ProjectMember member = invocation.getArgument(0);
            member.setId(UUID.randomUUID());
            return member;
        });
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        projectMemberService.addProjectMember(projectId, new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER));

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().payload()).containsEntry("recipientName", "memberuser");
    }

    @Test
    void addProjectMember_shouldUseTrimmedFullNameWhenAvailable() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setFullName("  Member Name  ");
        invitedUser.setEmail("member@example.com");

        User creator = new User();
        creator.setFullName("  Project Owner  ");
        creator.setEmail("creator@example.com");

        Project project = project(projectId);
        project.setName("Website Revamp");
        project.setCreatedBy(creator);

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project);
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(false);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> {
            ProjectMember member = invocation.getArgument(0);
            member.setId(UUID.randomUUID());
            return member;
        });
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        projectMemberService.addProjectMember(projectId, new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER));

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().payload()).containsEntry("recipientName", "Member Name");
        assertThat(requestCaptor.getValue().payload()).containsEntry("fullname", "Project Owner");
    }

    @Test
    void addProjectMember_shouldUseFallbackWhenDisplayNameFieldsAreMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setEmail("member@example.com");

        User creator = new User();

        Project project = project(projectId);
        project.setName("Website Revamp");
        project.setCreatedBy(creator);

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project);
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(false);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> {
            ProjectMember member = invocation.getArgument(0);
            member.setId(UUID.randomUUID());
            return member;
        });
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        projectMemberService.addProjectMember(projectId, new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER));

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().payload()).containsEntry("recipientName", "member@example.com");
        assertThat(requestCaptor.getValue().payload()).containsEntry("fullname", "Project Manager");
    }

    @Test
    void removeMember_shouldThrowWhenProjectMemberIdProvidedAndEmailMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(new User());

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByIdAndProject_IdAndDeletedAtIsNull(memberId, projectId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        RemoveMemberRequest request = new RemoveMemberRequest(memberId);

        assertThatThrownBy(() -> projectMemberService.removeMember(projectId, userId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));

        verify(notificationService, never()).sendEmail(any());
    }

    @Test
    void removeMember_shouldThrowWhenLastManagerRemovedById() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);
        member.setUser(user("manager@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByIdAndProject_IdAndDeletedAtIsNull(memberId, projectId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER)).thenReturn(1L);

        RemoveMemberRequest request = new RemoveMemberRequest(memberId);

        assertThatThrownBy(() -> projectMemberService.removeMember(projectId, userId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void removeMember_shouldMarkDeletedWhenUsingProjectMemberId() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(user("member@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByIdAndProject_IdAndDeletedAtIsNull(memberId, projectId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        projectMemberService.removeMember(projectId, userId, new RemoveMemberRequest(memberId));

        assertThat(member.getDeletedAt()).isNotNull();
        verify(projectMemberRepository).saveAndFlush(member);
        verify(notificationService).sendEmail(any(SendEmailRequest.class));

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_MEMBER_REMOVED);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.projectName()).isEqualTo("project");
        assertThat(context.oldData()).containsEntry("email", "member@example.com").containsEntry("role", "MEMBER").containsKey("deletedAt");
        assertThat(context.newData()).isNull();
        assertThat(context.description()).contains("removed from project");
    }

    @Test
    void removeMember_shouldMarkDeletedWhenUsingUserPath() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(user("member@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        projectMemberService.removeMember(projectId, userId, null);

        assertThat(member.getDeletedAt()).isNotNull();
        verify(projectMemberRepository).saveAndFlush(member);
        verify(announcementContextHolder).set(any(AnnouncementContext.class));
        verify(notificationService).sendEmail(any(SendEmailRequest.class));
    }

    @Test
    void removeMember_shouldThrowWhenAccessDenied() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        doThrow(new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .when(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        assertThatThrownBy(() -> projectMemberService.removeMember(projectId, userId, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
        verify(announcementContextHolder, never()).set(any(AnnouncementContext.class));
        verify(notificationService, never()).sendEmail(any());
    }

    @Test
    void removeMember_shouldFallThroughToUserLookupWhenProjectMemberIdIsMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);
        member.setUser(user("member@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER)).thenReturn(2L);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);

        projectMemberService.removeMember(projectId, userId, new RemoveMemberRequest(null));

        assertThat(member.getDeletedAt()).isNotNull();
        verify(projectMemberRepository).saveAndFlush(member);
        verify(announcementContextHolder).set(any(AnnouncementContext.class));
        verify(notificationService).sendEmail(any(SendEmailRequest.class));
    }

    @Test
    void removeMember_shouldAllowManagerRemovalWhenAnotherManagerExists() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);
        member.setUser(user("member@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER)).thenReturn(2L);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);

        projectMemberService.removeMember(projectId, userId, null);

        assertThat(member.getDeletedAt()).isNotNull();
        verify(projectMemberRepository).saveAndFlush(member);
        verify(announcementContextHolder).set(any(AnnouncementContext.class));
        verify(notificationService).sendEmail(any(SendEmailRequest.class));
    }

    @Test
    void removeMember_shouldWrapSecurityLoaderFailureAsUnauthorized() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(user("member@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenThrow(new RuntimeException("invalid security"));

        assertThatThrownBy(() -> projectMemberService.removeMember(projectId, userId, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(CommonErrorCode.UNAUTHORIZED));

        verify(announcementContextHolder, never()).set(any(AnnouncementContext.class));
        verify(notificationService, never()).sendEmail(any());
    }

    @Test
    void removeMember_shouldThrowWhenRemovedMemberEmailMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(new User());

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> projectMemberService.removeMember(projectId, userId, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));

        verify(notificationService, never()).sendEmail(any());
    }

    @Test
    void removeMember_shouldUseFallbackActorNameWhenActorNotFound() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(user("member@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);
        when(userRepository.findById(actorId)).thenReturn(Optional.empty());

        projectMemberService.removeMember(projectId, userId, null);

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().payload()).containsEntry("message", "A project manager removed you from project 'project'.");
    }

    @Test
    void removeMember_shouldUseActorEmailWhenActorHasNoNameOrUsername() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(user("member@example.com"));

        User actor = new User();
        actor.setEmail("actor@example.com");

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));

        projectMemberService.removeMember(projectId, userId, null);

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().payload()).containsEntry("message", "actor@example.com removed you from project 'project'.");
    }

    @Test
    void removeMember_shouldFallbackActorWhenSecurityReturnsNull() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(user("member@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn((UUID) null);

        projectMemberService.removeMember(projectId, userId, null);

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().payload()).containsEntry("message", "A project manager removed you from project 'project'.");
    }

    @Test
    void addProjectMember_shouldUseEmailWhenDisplayNameFieldsAreMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setId(userId);
        invitedUser.setEmail("member@example.com");

        User creator = new User();
        creator.setEmail("creator@example.com");

        Project project = project(projectId);
        project.setName("Website Revamp");
        project.setCreatedBy(creator);

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project);
        when(userRepository.findById(userId)).thenReturn(Optional.of(invitedUser));
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(false);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> {
            ProjectMember member = invocation.getArgument(0);
            member.setId(UUID.randomUUID());
            return member;
        });
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(UUID.randomUUID());

        projectMemberService.addProjectMember(projectId, new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER));

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());
        assertThat(requestCaptor.getValue().payload()).containsEntry("recipientName", "member@example.com");
        assertThat(requestCaptor.getValue().payload()).containsEntry("fullname", "creator@example.com");
    }

    @Test
    void removeMember_shouldThrowWhenMemberIdProvidedButNotFound() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByIdAndProject_IdAndDeletedAtIsNull(memberId, projectId)).thenReturn(Optional.empty());

        RemoveMemberRequest request = new RemoveMemberRequest(memberId);

        assertThatThrownBy(() -> projectMemberService.removeMember(projectId, userId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void removeMember_shouldThrowWhenLastManagerRemoved() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);
        member.setUser(user("manager@example.com"));

        when(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND)).thenReturn(project(projectId));
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER)).thenReturn(1L);

        assertThatThrownBy(() -> projectMemberService.removeMember(projectId, userId, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void leaveProject_shouldThrowWhenLastManagerLeaves() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);
        member.setUser(user("manager@example.com"));

        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER)).thenReturn(1L);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(userId);

        assertThatThrownBy(() -> projectMemberService.leaveProject(projectId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
    }

    @Test
    void leaveProject_shouldThrowWhenProjectDoesNotExist() {
        UUID projectId = UUID.randomUUID();

        doThrow(new BusinessException(ProjectErrorCode.PROJECT_NOT_FOUND))
                .when(projectAccessValidator).ensureProjectExists(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);

        assertThatThrownBy(() -> projectMemberService.leaveProject(projectId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_NOT_FOUND));
    }

    @Test
    void leaveProject_shouldThrowWhenMemberIsMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(userId);
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectMemberService.leaveProject(projectId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));

        verify(projectMemberRepository, never()).saveAndFlush(any(ProjectMember.class));
        verify(announcementContextHolder, never()).set(any(AnnouncementContext.class));
        verify(notificationService, never()).sendEmail(any());
    }

    @Test
    void leaveProject_shouldAllowManagerToLeaveWhenAnotherManagerExists() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);
        member.setUser(user("member@example.com"));

        doNothing().when(projectAccessValidator).ensureProjectExists(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(userId);
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER)).thenReturn(2L);
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

        projectMemberService.leaveProject(projectId);

        assertThat(member.getDeletedAt()).isNotNull();
        verify(projectMemberRepository).saveAndFlush(member);
        verify(announcementContextHolder).set(any(AnnouncementContext.class));
    }

    @Test
    void buildMemberSnapshot_shouldHandleNullUserAndRole() {
        ProjectMember member = new ProjectMember();

        @SuppressWarnings("unchecked")
        Map<String, Object> snapshot = invokePrivate("buildMemberSnapshot", new Class<?>[]{ProjectMember.class}, member);

        assertThat(snapshot).isEmpty();
    }

    @Test
    void buildAddedMessage_shouldFallbackWhenProjectIsMissing() {
        ProjectMember member = new ProjectMember();
        User invitedUser = new User();
        invitedUser.setEmail("   ");
        member.setUser(invitedUser);

        String message = invokePrivate("buildAddedMessage", new Class<?>[]{Project.class, ProjectMember.class}, null, member);

        assertThat(message).isEqualTo("Member 'unknown' joined project 'project'. created by unknown");
    }

    @Test
    void buildAddedMessage_shouldFallbackWhenCreatorEmailIsMissing() {
        Project project = project(UUID.randomUUID());
        project.setName("Website Revamp");

        User creator = new User();
        creator.setEmail("   ");
        project.setCreatedBy(creator);

        ProjectMember member = new ProjectMember();

        String message = invokePrivate("buildAddedMessage", new Class<?>[]{Project.class, ProjectMember.class}, project, member);

        assertThat(message).isEqualTo("Member 'unknown' joined project 'Website Revamp'. created by unknown");
    }

    @Test
    void requireMemberEmail_shouldThrowWhenMemberIsNull() {
        assertThatThrownBy(() -> invokePrivate("requireMemberEmail", new Class<?>[]{ProjectMember.class}, (Object) null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));
    }

    @Test
    void requireMemberEmail_shouldThrowWhenUserIsNull() {
        ProjectMember member = new ProjectMember();

        assertThatThrownBy(() -> invokePrivate("requireMemberEmail", new Class<?>[]{ProjectMember.class}, member))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ProjectErrorCode.PROJECT_INVALID_INPUT));
    }

    @Test
    void sendAddMemberEmail_shouldUseFallbacksWhenProjectAndRoleAreMissing() {
        UUID projectId = UUID.randomUUID();

        User invitedUser = new User();
        invitedUser.setEmail("member@example.com");

        ProjectMember member = new ProjectMember();
        member.setUser(invitedUser);

        invokePrivate("sendAddMemberEmail", new Class<?>[]{UUID.class, Project.class, ProjectMember.class}, projectId, null, member);

        ArgumentCaptor<SendEmailRequest> requestCaptor = ArgumentCaptor.forClass(SendEmailRequest.class);
        verify(notificationService).sendEmail(requestCaptor.capture());

        SendEmailRequest sentRequest = requestCaptor.getValue();
        assertThat(sentRequest.emailType()).isEqualTo(EmailType.PROJECT_INVITE);
        assertThat(sentRequest.recipients()).containsExactly("member@example.com");
        assertThat(sentRequest.payload()).containsEntry("recipientName", "member@example.com");
        assertThat(sentRequest.payload()).containsEntry("fullname", "Project Manager");
        assertThat(sentRequest.payload()).containsEntry("projectName", "project");
        assertThat(sentRequest.payload()).containsEntry("role", ProjectMemberRole.MEMBER.name());
        assertThat(sentRequest.payload()).containsEntry("projectUrl", String.format("https://yourapp.com/projects/%s", projectId));
    }

    @Test
    void leaveProject_shouldMarkDeletedAndLogWhenValid() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ProjectMember member = new ProjectMember();
        member.setRole(ProjectMemberRole.MEMBER);
        member.setUser(user("member@example.com"));

        doNothing().when(projectAccessValidator).ensureProjectExists(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(userId);
        when(projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)).thenReturn(Optional.of(member));
        when(projectMemberRepository.saveAndFlush(any(ProjectMember.class))).thenAnswer(invocation -> invocation.getArgument(0));

        projectMemberService.leaveProject(projectId);

        assertThat(member.getDeletedAt()).isNotNull();
        verify(projectMemberRepository).saveAndFlush(member);

        ArgumentCaptor<AnnouncementContext> contextCaptor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(contextCaptor.capture());
        AnnouncementContext context = contextCaptor.getValue();
        assertThat(context.actionType()).isEqualTo(ActionType.PROJECT_MEMBER_LEFT);
        assertThat(context.entityType()).isEqualTo(EntityType.PROJECT);
        assertThat(context.entityId()).isEqualTo(projectId);
        assertThat(context.projectName()).isEqualTo("project");
        assertThat(context.oldData()).containsEntry("email", "member@example.com").containsEntry("role", "MEMBER").containsKey("deletedAt");
        assertThat(context.newData()).isNull();
        assertThat(context.description()).contains("left project");
    }

    private Project project(UUID projectId) {
        Project project = new Project();
        project.setId(projectId);
        return project;
    }

    private User user(String email) {
        User user = new User();
        user.setEmail(email);
        return user;
    }

    @SuppressWarnings("unchecked")
    private <T> T invokePrivate(String methodName, Class<?>[] parameterTypes, Object... args) {
        try {
            Method method = ProjectMemberCommandServiceImpl.class.getDeclaredMethod(methodName, parameterTypes);
            method.setAccessible(true);
            return (T) method.invoke(projectMemberService, args);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException(cause);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
