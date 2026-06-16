package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.aop.AnnouncementContextHolder;
import sdc.taskmanagement.common.aop.AnnouncementTrigger;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;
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
import sdc.taskmanagement.service.NotificationService;
import sdc.taskmanagement.service.ProjectMemberCommandService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service implementation for project member write operations.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ProjectMemberCommandServiceImpl implements ProjectMemberCommandService {

    private static final String PROJECT_URL_TEMPLATE = "https://yourapp.com/projects/%s";

    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final SecurityUtil securityUtil;
    private final ProjectAccessValidator projectAccessValidator;
    private final AnnouncementContextHolder announcementContextHolder;
    private final ProjectMemberMapper projectMemberMapper;
    private final NotificationService notificationService;

    private static final String DEFAULT_MEMBER_FALLBACK_NAME = "Member '";
    private static final String DEFAULT_PROJECT_MANAGER_FALLBACK_NAME = "A project manager";

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.PROJECT_MEMBER_ADDED)
    public ProjectMemberData addProjectMember(UUID projectId, AddProjectMemberRequest request) {
        Project project = projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        if (request == null || request.userId() == null || request.role() == null) {
            throw new BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
        }

        User invitedUser = userRepository.findById(request.userId())
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));

        if (projectMemberRepository.existsByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, request.userId())) {
            throw new BusinessException(ProjectErrorCode.PROJECT_MEMBER_ALREADY_EXISTS);
        }

        ProjectMember member = new ProjectMember();
        member.setProject(project);
        member.setUser(invitedUser);
        member.setRole(request.role());
        member.setJoinedAt(OffsetDateTime.now());

        ProjectMember savedMember = projectMemberRepository.saveAndFlush(member);

        AnnouncementContext announcementContext = buildMemberAddedAnnouncementContext(projectId, project, savedMember);
        sendAddMemberEmail(projectId, project, savedMember);
        announcementContextHolder.set(announcementContext);

        return projectMemberMapper.mapMemberData(savedMember);
    }

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.PROJECT_MEMBER_ROLE_CHANGED)
    public ProjectMemberData updateMemberRole(UUID projectId, UUID userId, UpdateMemberRoleRequest request) {
        projectAccessValidator.ensureProjectExists(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        if (request == null || request.role() == null) {
            throw new BusinessException(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID);
        }

        ProjectMember member = getActiveMemberOrThrow(projectId, userId);
        Project project = member.getProject();
        Map<String, Object> oldData = buildMemberSnapshot(member);
        ProjectMemberRole oldRole = member.getRole();
        if (member.getRole() == ProjectMemberRole.PROJECT_MANAGER
                && request.role() != ProjectMemberRole.PROJECT_MANAGER
                && isLastManager(projectId)) {
            throw new BusinessException(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID);
        }

        member.setRole(request.role());
        ProjectMember savedMember = projectMemberRepository.saveAndFlush(member);

        announcementContextHolder.set(buildMemberRoleChangedAnnouncementContext(
            projectId,
            project,
            savedMember,
            oldData,
            oldRole,
            request.role()
        ));

        return projectMemberMapper.mapMemberData(savedMember);
    }

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.PROJECT_MEMBER_REMOVED)
    public void removeMember(UUID projectId, UUID userId, RemoveMemberRequest request) {
        Project project = projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        ProjectMember member = resolveActiveMember(projectId, userId, request);
        if (member.getRole() == ProjectMemberRole.PROJECT_MANAGER && isLastManager(projectId)) {
            throw new BusinessException(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID);
        }

        member.setDeletedAt(OffsetDateTime.now());
        projectMemberRepository.saveAndFlush(member);
        AnnouncementContext announcementContext = buildMemberRemovedAnnouncementContext(projectId, member);
        sendRemoveMemberEmail(project, member);
        announcementContextHolder.set(announcementContext);
    }

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.PROJECT_MEMBER_LEFT)
    public void leaveProject(UUID projectId) {
        projectAccessValidator.ensureProjectExists(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);

        UUID currentUserId = securityUtil.getCurrentUserIdFromToken();
        ProjectMember member = getActiveMemberOrThrow(projectId, currentUserId);
        if (member.getRole() == ProjectMemberRole.PROJECT_MANAGER && isLastManager(projectId)) {
            throw new BusinessException(ProjectErrorCode.PROJECT_MEMBER_ROLE_INVALID);
        }

        member.setDeletedAt(OffsetDateTime.now());
        projectMemberRepository.saveAndFlush(member);
        announceMemberLeft(projectId, member);
    }

    private ProjectMember getActiveMemberOrThrow(UUID projectId, UUID userId) {
        return projectMemberRepository.findByProject_IdAndUser_IdAndDeletedAtIsNull(projectId, userId)
                .orElseThrow(() -> new BusinessException(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));
    }

    private ProjectMember resolveActiveMember(UUID projectId, UUID userId, RemoveMemberRequest request) {
        if (request != null && request.projectMemberId() != null) {
            return projectMemberRepository.findByIdAndProject_IdAndDeletedAtIsNull(request.projectMemberId(), projectId)
                    .orElseThrow(() -> new BusinessException(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));
        }

        return getActiveMemberOrThrow(projectId, userId);
    }

    private boolean isLastManager(UUID projectId) {
        return projectMemberRepository.countByProject_IdAndRoleAndDeletedAtIsNull(projectId, ProjectMemberRole.PROJECT_MANAGER) <= 1;
    }

    private AnnouncementContext buildMemberAddedAnnouncementContext(UUID projectId, Project project, ProjectMember member) {
        UUID actorId = resolveActorIdOrThrow();
        User actor = resolveActor(actorId);

        return buildMemberAnnouncementContext(new MemberAnnouncementInput(
                ActionType.PROJECT_MEMBER_ADDED,
                projectId,
                project,
                actorId,
                actor,
                null,
                buildMemberSnapshot(member),
                buildAddedMessage(project, member)
        ));
    }

    private AnnouncementContext buildMemberRoleChangedAnnouncementContext(
            UUID projectId,
            Project project,
            ProjectMember member,
            Map<String, Object> oldData,
            ProjectMemberRole oldRole,
            ProjectMemberRole newRole
        ) {
        UUID actorId = resolveActorIdOrThrow();
        User actor = resolveActor(actorId);

        return buildMemberAnnouncementContext(new MemberAnnouncementInput(
                ActionType.PROJECT_MEMBER_ROLE_CHANGED,
                projectId,
                project,
                actorId,
                actor,
                oldData,
                buildMemberSnapshot(member),
                buildRoleChangedMessage(project, member, oldRole, newRole, actor)
        ));
    }

    private AnnouncementContext buildMemberRemovedAnnouncementContext(UUID projectId, ProjectMember member) {
        UUID actorId = resolveActorIdOrThrow();
        User actor = resolveActor(actorId);

        return buildMemberAnnouncementContext(new MemberAnnouncementInput(
                ActionType.PROJECT_MEMBER_REMOVED,
                projectId,
                member.getProject(),
                actorId,
                actor,
                buildMemberSnapshot(member),
                null,
                buildRemovedMessage(member)
        ));
    }

    private void announceMemberLeft(UUID projectId, ProjectMember member) {
        UUID actorId = securityUtil.getCurrentUserIdFromToken();
        User actor = resolveActor(actorId);

        announcementContextHolder.set(buildMemberAnnouncementContext(new MemberAnnouncementInput(
                ActionType.PROJECT_MEMBER_LEFT,
                projectId,
                member.getProject(),
                actorId,
                actor,
                buildMemberSnapshot(member),
                null,
                buildLeftMessage(member)
        )));
    }

    private AnnouncementContext buildMemberAnnouncementContext(MemberAnnouncementInput input) {
        return AnnouncementContext.builder()
                .actionType(input.actionType())
                .entityType(EntityType.PROJECT)
                .entityId(input.projectId())
                .actorId(input.actorId())
                .actorName(resolveDisplayName(input.actor(), DEFAULT_PROJECT_MANAGER_FALLBACK_NAME))
                .projectName(resolveProjectName(input.project()))
                .oldData(input.oldData())
                .newData(input.newData())
                .description(input.description())
                .build();
    }


    private Map<String, Object> buildMemberSnapshot(ProjectMember member) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (member.getId() != null) {
            snapshot.put("projectMemberId", member.getId().toString());
        }
        if (member.getUser() != null) {
            if (member.getUser().getId() != null) {
                snapshot.put("userId", member.getUser().getId().toString());
            }
            if (StringUtils.hasText(member.getUser().getEmail())) {
                snapshot.put("email", member.getUser().getEmail().trim());
            }
        }
        if (member.getRole() != null) {
            snapshot.put("role", member.getRole().name());
        }
        if (member.getJoinedAt() != null) {
            snapshot.put("joinedAt", member.getJoinedAt().toString());
        }
        if (member.getDeletedAt() != null) {
            snapshot.put("deletedAt", member.getDeletedAt().toString());
        }
        return snapshot;
    }

    private String buildAddedMessage(Project project, ProjectMember member) {
        String projectOwner = project != null && project.getCreatedBy() != null && StringUtils.hasText(project.getCreatedBy().getEmail())
                ? project.getCreatedBy().getEmail().trim()
                : "unknown";
        String projectName = project != null && StringUtils.hasText(project.getName()) ? project.getName().trim() : "project";
        String memberEmail = resolveMemberEmail(member);
        return DEFAULT_MEMBER_FALLBACK_NAME + memberEmail + "' joined project '" + projectName + "'. created by " + projectOwner;
    }

    private String buildRemovedMessage(ProjectMember member) {
        String memberEmail = resolveMemberEmail(member);
        return DEFAULT_MEMBER_FALLBACK_NAME + memberEmail + "' was removed from project.";
    }

    private String buildLeftMessage(ProjectMember member) {
        String memberEmail = resolveMemberEmail(member);
        return DEFAULT_MEMBER_FALLBACK_NAME + memberEmail + "' left project.";
    }

    private String buildRoleChangedMessage(Project project, ProjectMember member, ProjectMemberRole oldRole, ProjectMemberRole newRole, User actor) {
        String actorName = resolveDisplayName(actor, DEFAULT_PROJECT_MANAGER_FALLBACK_NAME);
        String projectName = resolveProjectName(project);
        String memberEmail = resolveMemberEmail(member);
        return actorName + " changed role of member '" + memberEmail + "' in project '" + projectName + "' from '"
                + oldRole + "' to '" + newRole + "'.";
    }

    private String resolveMemberEmail(ProjectMember member) {
        if (member.getUser() == null || !StringUtils.hasText(member.getUser().getEmail())) {
            return "unknown";
        }
        return member.getUser().getEmail().trim();
    }

    private void sendAddMemberEmail(UUID projectId, Project project, ProjectMember member) {
        String recipientEmail = requireMemberEmail(member);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("recipientName", resolveDisplayName(member.getUser(), recipientEmail));
        payload.put("fullname", resolveDisplayName(project != null ? project.getCreatedBy() : null, "Project Manager"));
        payload.put("projectName", resolveProjectName(project));
        payload.put("role", member.getRole() != null ? member.getRole().name() : ProjectMemberRole.MEMBER.name());
        payload.put("projectUrl", String.format(PROJECT_URL_TEMPLATE, projectId));

        notificationService.sendEmail(new SendEmailRequest(
                EmailType.PROJECT_INVITE,
                payload,
                List.of(recipientEmail)
        ));
    }

    private void sendRemoveMemberEmail(Project project, ProjectMember member) {
        String recipientEmail = requireMemberEmail(member);
        String projectName = resolveProjectName(project);
        String actorName = resolveDisplayName(resolveActor(resolveActorIdOrThrow()), DEFAULT_PROJECT_MANAGER_FALLBACK_NAME);
        Map<String, Object> payload = Map.of(
                "message", actorName + " removed you from project '" + projectName + "'."
        );

        notificationService.sendEmail(new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                payload,
                List.of(recipientEmail)
        ));
    }

    private String requireMemberEmail(ProjectMember member) {
        if (member == null || member.getUser() == null || !StringUtils.hasText(member.getUser().getEmail())) {
            throw new BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
        }
        return member.getUser().getEmail().trim();
    }

    private String resolveProjectName(Project project) {
        if (project != null && StringUtils.hasText(project.getName())) {
            return project.getName().trim();
        }
        return "project";
    }

    private String resolveDisplayName(User user, String fallback) {
        if (user == null) {
            return fallback;
        }
        if (StringUtils.hasText(user.getFullName())) {
            return user.getFullName().trim();
        }
        if (StringUtils.hasText(user.getUsername())) {
            return user.getUsername().trim();
        }
        if (StringUtils.hasText(user.getEmail())) {
            return user.getEmail().trim();
        }
        return fallback;
    }

    private UUID resolveActorIdOrThrow() {
        try {
            return securityUtil.getCurrentUserIdFromToken();
        } catch (RuntimeException ex) {
            ExceptionLogHelper.warnRootCause(log, ex, "Failed to resolve actor from security context");
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
        }
    }

    private User resolveActor(UUID actorId) {
        if (actorId == null) {
            return null;
        }
        return userRepository.findById(actorId).orElse(null);
    }

    private record MemberAnnouncementInput(
            ActionType actionType,
            UUID projectId,
            Project project,
            UUID actorId,
            User actor,
            Map<String, Object> oldData,
            Map<String, Object> newData,
            String description
    ) {
    }
}
