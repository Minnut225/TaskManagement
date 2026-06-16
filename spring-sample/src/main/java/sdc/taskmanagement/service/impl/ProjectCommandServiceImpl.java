package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.AnnouncementContextHolder;
import sdc.taskmanagement.common.aop.AnnouncementTrigger;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.project.ProjectCreateData;
import sdc.taskmanagement.dto.project.ProjectCreateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateData;
import sdc.taskmanagement.dto.project.ProjectUpdateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusData;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusRequest;
import sdc.taskmanagement.entity.Project;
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
import sdc.taskmanagement.service.ProjectCommandService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;

/**
 * Implementation of project write operations.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class ProjectCommandServiceImpl implements ProjectCommandService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;
    private final SecurityUtil securityUtil;
    private final ProjectAccessValidator projectAccessValidator;
    private final AnnouncementContextHolder announcementContextHolder;
    private final ProjectMapper projectMapper;

    private static final String STATUS = "status";
    private static final String PROJECT_MUST_NOT_BE_NULL_MESSAGE = "project must not be null";

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.PROJECT_CREATED)
    public ProjectCreateData createProject(ProjectCreateRequest request) {

        UUID currentUserId = securityUtil.getCurrentUserIdFromToken();
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));

        boolean isDuplicated = projectRepository.existsByNameAndCreatedByAndDeletedAtIsNull(request.name(), currentUser);

        if (isDuplicated) {
            throw new BusinessException(ProjectErrorCode.PROJECT_DUPLICATE_NAME);
        }

        Project project = projectMapper.toProjectEntity(request, currentUser);

        try {
            project = projectRepository.saveAndFlush(project);
            projectMemberRepository.saveAndFlush(projectMapper.toProjectMember(project, currentUser));
        } catch (DataIntegrityViolationException ex) {
            throw mapPersistenceException(ex);
        }

        announcementContextHolder.set(buildProjectCreateAnnouncementContext(project, currentUserId, currentUser));

        return projectMapper.mapCreateData(project);
    }

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.PROJECT_UPDATED)
    public ProjectUpdateData updateProject(UUID projectId, ProjectUpdateRequest request) {
        Project project = Objects.requireNonNull(
                projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND),
                PROJECT_MUST_NOT_BE_NULL_MESSAGE
        );
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);



        String oldProjectName = resolveProjectName(project);
        String oldDescription = project.getDescription();
        ProjectStatus oldStatus = project.getStatus();

        if (projectRepository.existsByNameAndIdNotAndDeletedAtIsNull(request.name(), projectId)) {
            throw new BusinessException(ProjectErrorCode.PROJECT_DUPLICATE_NAME);
        }

        projectMapper.updateProjectEntity(project, request);

        try {
            project = projectRepository.saveAndFlush(project);
        } catch (DataIntegrityViolationException ex) {
            throw mapPersistenceException(ex);
        }

        UUID currentUserId = securityUtil.getCurrentUserIdFromToken();
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));

        announcementContextHolder.set(buildProjectUpdateAnnouncementContext(
            project,
            oldProjectName,
            oldDescription,
            oldStatus,
            currentUserId,
            currentUser
        ));

        return projectMapper.mapUpdateData(project, currentUser);
    }

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.PROJECT_STATUS_CHANGED)
    public ProjectUpdateStatusData updateProjectStatus(UUID projectId, ProjectUpdateStatusRequest request) {
        Project project = Objects.requireNonNull(
                projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND),
                PROJECT_MUST_NOT_BE_NULL_MESSAGE
        );
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);
        ProjectStatus oldStatus = project.getStatus();
        UUID actorId = securityUtil.getCurrentUserIdFromToken();

        try {
            project.setStatus(request.status());
            project.setUpdatedAt(OffsetDateTime.now());
            project = projectRepository.saveAndFlush(project);
        } catch (DataIntegrityViolationException ex) {
            throw mapPersistenceException(ex);
        }

        announcementContextHolder.set(buildProjectStatusAnnouncementContext(
                project,
                oldStatus,
                project.getStatus(),
                actorId,
                userRepository.findById(actorId).orElse(null)
        ));

        return new ProjectUpdateStatusData(project.getId(), project.getStatus());
    }

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.PROJECT_DELETED)
    public void deleteProject(UUID projectId) {
        Project project = Objects.requireNonNull(
                projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND),
                PROJECT_MUST_NOT_BE_NULL_MESSAGE
        );
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        String projectName = resolveProjectName(project);
        ProjectStatus oldStatus = project.getStatus();
        Map<String, Object> oldData = buildProjectSnapshot(projectName, project.getDescription(), oldStatus);

        try {
            project.setDeletedAt(OffsetDateTime.now());
            projectRepository.saveAndFlush(project);
        } catch (DataIntegrityViolationException ex) {
            throw mapPersistenceException(ex);
        }

        UUID currentUserId = securityUtil.getCurrentUserIdFromToken();
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));

        announcementContextHolder.set(buildProjectDeleteAnnouncementContext(
                project,
                projectName,
                oldStatus,
                oldData,
                currentUserId,
                currentUser
        ));
    }

    private BusinessException mapPersistenceException(DataIntegrityViolationException ex) {
        String message = ex.getMostSpecificCause().getMessage();

        if (message != null && message.toLowerCase(Locale.ROOT).contains("name")) {
            return new BusinessException(ProjectErrorCode.PROJECT_DUPLICATE_NAME);
        }

        return new BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
    }

    private AnnouncementContext buildProjectStatusAnnouncementContext(
            Project project,
            ProjectStatus oldStatus,
            ProjectStatus newStatus,
            UUID actorId,
            User actor
    ) {
        Objects.requireNonNull(project, PROJECT_MUST_NOT_BE_NULL_MESSAGE);
        String projectName = resolveProjectName(project);
        String actorName = resolveActorName(actor);
        Map<String, Object> oldData = oldStatus == null ? null : Map.of(STATUS, oldStatus.name());
        Map<String, Object> newData = newStatus == null ? null : Map.of(STATUS, newStatus.name());

        return AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_STATUS_CHANGED)
                .entityType(EntityType.PROJECT)
                .entityId(project.getId())
                .actorId(actorId)
                .actorName(actorName)
                .projectName(projectName)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .oldData(oldData)
                .newData(newData)
                .description(actorName + " changed project status from '" + oldStatus
                        + "' to '" + newStatus
                        + "' in project '" + projectName + "'.")
                .build();
    }

    private AnnouncementContext buildProjectCreateAnnouncementContext(Project project, UUID actorId, User actor) {
        Objects.requireNonNull(project, PROJECT_MUST_NOT_BE_NULL_MESSAGE);
        String projectName = resolveProjectName(project);
        String actorName = resolveActorName(actor);

        return AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_CREATED)
                .entityType(EntityType.PROJECT)
                .entityId(project.getId())
                .actorId(actorId)
                .actorName(actorName)
                .projectName(projectName)
                .oldStatus(null)
                .newStatus(project.getStatus())
                .oldData(null)
                .newData(buildProjectSnapshot(projectName, project.getDescription(), project.getStatus()))
                .description(actorName + " created project '" + projectName + "'.")
                .build();
    }

    private AnnouncementContext buildProjectUpdateAnnouncementContext(
            Project project,
            String oldProjectName,
            String oldDescription,
            ProjectStatus oldStatus,
            UUID actorId,
            User actor
    ) {
        Objects.requireNonNull(project, PROJECT_MUST_NOT_BE_NULL_MESSAGE);
        String projectName = resolveProjectName(project);
        String actorName = resolveActorName(actor);

        return AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_UPDATED)
                .entityType(EntityType.PROJECT)
                .entityId(project.getId())
                .actorId(actorId)
                .actorName(actorName)
                .projectName(projectName)
                .oldStatus(oldStatus)
                .newStatus(project.getStatus())
                .oldData(buildProjectSnapshot(oldProjectName, oldDescription, oldStatus))
                .newData(buildProjectSnapshot(projectName, project.getDescription(), project.getStatus()))
                .description(actorName + " updated project '" + oldProjectName + "' to '" + projectName + "'.")
                .build();
    }

    private AnnouncementContext buildProjectDeleteAnnouncementContext(
            Project project,
            String projectName,
            ProjectStatus oldStatus,
            Map<String, Object> oldData,
            UUID actorId,
            User actor
    ) {
        Objects.requireNonNull(project, PROJECT_MUST_NOT_BE_NULL_MESSAGE);
        String actorName = resolveActorName(actor);

        return AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_DELETED)
                .entityType(EntityType.PROJECT)
                .entityId(project.getId())
                .actorId(actorId)
                .actorName(actorName)
                .projectName(projectName)
                .oldStatus(oldStatus)
                .newStatus(null)
                .oldData(oldData)
                .newData(null)
                .description(actorName + " deleted project '" + projectName + "'.")
                .build();
    }

    private Map<String, Object> buildProjectSnapshot(String name, String description, ProjectStatus status) {
        Map<String, Object> snapshot = new LinkedHashMap<>();

        if (name != null && !name.isBlank()) {
            snapshot.put("name", name.trim());
        }

        if (description != null && !description.isBlank()) {
            snapshot.put("description", description.trim());
        }

        if (status != null) {
            snapshot.put(STATUS, status.name());
        }

        return snapshot;
    }

    private String resolveProjectName(Project project) {
        if (project != null && project.getName() != null && !project.getName().isBlank()) {
            return project.getName().trim();
        }

        return "project";
    }

    private String resolveActorName(User actor) {
        if (actor == null) {
            return "A member";
        }

        if (actor.getFullName() != null && !actor.getFullName().isBlank()) {
            return actor.getFullName().trim();
        }

        if (actor.getEmail() != null && !actor.getEmail().isBlank()) {
            return actor.getEmail().trim();
        }

        if (actor.getUsername() != null && !actor.getUsername().isBlank()) {
            return actor.getUsername().trim();
        }

        return "A member";
    }
}
