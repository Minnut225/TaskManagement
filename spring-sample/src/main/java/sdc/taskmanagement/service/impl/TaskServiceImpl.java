package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.aop.AnnouncementContextHolder;
import sdc.taskmanagement.common.aop.AnnouncementTrigger;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;
import sdc.taskmanagement.common.validation.DateTimeRangeValidator;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.dto.task.*;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentDTO;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentRequest;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelUnassignRequest;
import sdc.taskmanagement.entity.*;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.TaskErrorCode;
import sdc.taskmanagement.enums.TaskStatus;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.model.TaskAssignmentId;
import sdc.taskmanagement.model.TaskLabelId;
import sdc.taskmanagement.model.TaskSpecification;
import sdc.taskmanagement.repository.*;
import sdc.taskmanagement.service.NotificationService;
import sdc.taskmanagement.service.TaskService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Function;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;
    private final TaskAssignmentRepository taskAssignmentRepository;
    private final TaskLabelRepository taskLabelRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final LabelRepository labelRepository;
    private final UserRepository userRepository;
    private final AnnouncementContextHolder announcementContextHolder;
    private final NotificationService notificationService;
    private final SecurityUtil securityUtil;

    private static final String DEFAULT_PROJECT_NAME = "project";
    private static final String IN_PROJECT_CONTEXT = "' in project '";

    /**
     * <PRE>
     * 1.Function name:
     *    assignLabel
     *
     * 2.The outline:
     *         Assigns a label to a task.
     *
     * 3.Function explanation:
     *         Validates the task and label existence, ensures they belong to the same project,
     *         checks if the label is not already assigned, creates a new TaskLabel entity,
     *         saves it to the repository, and returns the assignment DTO.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * 
     * @param taskId  the ID of the task to assign the label to
     * @param request the request containing the label ID
     * @return TaskLabelAssignmentDTO with the task and label IDs
     */
    @Override
    @AnnouncementTrigger(ActionType.TASK_LABEL_ASSIGNED)
    public TaskLabelAssignmentDTO assignLabel(UUID taskId, TaskLabelAssignmentRequest request) {
        if (request == null || request.labelId() == null) {
            throw new BusinessException(TaskErrorCode.INVALID_INPUT);
        }

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND));

        Label label = labelRepository.findById(request.labelId())
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND_LABEL));

        if (!task.getProject().getId().equals(label.getProject().getId())) {
            throw new BusinessException(TaskErrorCode.LABEL_PROJECT_MISMATCH);
        }

        boolean exists = taskLabelRepository.existsByTask_IdAndLabel_Id(taskId, request.labelId());
        if (exists) {
            throw new BusinessException(TaskErrorCode.LABEL_ALREADY_ASSIGNED);
        }

        TaskLabel taskLabel = new TaskLabel();
        TaskLabelId taskLabelId = new TaskLabelId();
        taskLabelId.setTaskId(taskId);
        taskLabelId.setLabelId(request.labelId());

        taskLabel.setId(taskLabelId);
        taskLabel.setTask(task);
        taskLabel.setLabel(label);

        UUID actorId = securityUtil.getCurrentUserIdFromToken();

        taskLabelRepository.save(taskLabel);

        User actor = userRepository.findById(actorId).orElse(null);
        announcementContextHolder.set(buildTaskLabelAnnouncementContext(task, label, actorId, actor, true));

        return TaskLabelAssignmentDTO.builder()
                .taskId(taskId)
                .labelId(request.labelId())
                .build();
    }

    /**
     * <PRE>
     * 1.Function name:
     *    unassignLabel
     *
     * 2.The outline:
     *         Unassigns a label from a task.
     *
     * 3.Function explanation:
     *         Validates the task and label existence, ensures they belong to the same project,
     *         checks if the label is assigned, and deletes the TaskLabel association.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * 
     * @param taskId  the ID of the task to unassign the label from
     * @param request the request containing the label ID
     */
    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.TASK_LABEL_UNASSIGNED)
    public void unassignLabel(UUID taskId, TaskLabelUnassignRequest request) {
        if (request == null || request.labelId() == null) {
            throw new BusinessException(TaskErrorCode.INVALID_INPUT);
        }

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND));

        Label label = labelRepository.findById(request.labelId())
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND_LABEL));

        if (!task.getProject().getId().equals(label.getProject().getId())) {
            throw new BusinessException(TaskErrorCode.LABEL_PROJECT_MISMATCH);
        }

        boolean exists = taskLabelRepository.existsByTask_IdAndLabel_Id(taskId, request.labelId());
        if (!exists) {
            throw new BusinessException(TaskErrorCode.LABEL_NOT_ASSIGNED);
        }

        UUID actorId = securityUtil.getCurrentUserIdFromToken();

        taskLabelRepository.deleteByTask_IdAndLabel_Id(taskId, request.labelId());

        User actor = userRepository.findById(actorId).orElse(null);
        announcementContextHolder.set(buildTaskLabelAnnouncementContext(task, label, actorId, actor, false));
    }

    @Override
    public TaskSearchResponse search(UUID projectId, TaskSearchRequest request) {

        // 1. Build Pageable
        Sort sort;
        var sortRequest = request.getSort();

        if (sortRequest != null && sortRequest.getSortBy() != null) {
            Sort.Direction direction = "ASC".equalsIgnoreCase(sortRequest.getSortOrder())
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;

            sort = Sort.by(direction, sortRequest.getSortBy());
        } else {
            sort = Sort.by("createdAt").descending();
        }

        Pageable pageable = PageRequest.of(
                request.getPagination().getPage() - 1,
                request.getPagination().getPageSize(),
                sort);

        // 2. Build Specification
        Specification<Task> spec = Specification
                .where(TaskSpecification.distinct())
                .and(TaskSpecification.hasNoDeletedAt())
                .and(TaskSpecification.hasProjectId(projectId))
                .and(TaskSpecification.hasNoParent())
                .and(TaskSpecification.hasTitle(normalize(request.getFilters().getTitle())))
                .and(TaskSpecification.hasStatus(normalize(request.getFilters().getStatus())))
                .and(TaskSpecification.hasLabel(normalize(request.getFilters().getLabel())))
                .and(TaskSpecification.hasAssignee(normalize(request.getFilters().getAssigneeName())));

        // 3. Query
        Page<Task> page = taskRepository.findAll(spec, pageable);

        List<TaskSearchResponse.TaskItem> items = page.getContent()
                .stream()
                .map(this::toItem)
                .toList();

        TaskSearchResponse.Pagination pagination = TaskSearchResponse.Pagination.builder()
                .page(page.getNumber() + 1)
                .pageSize(page.getSize())
                .total(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .hasNext(page.hasNext())
                .build();

        // 6. Return
        return new TaskSearchResponse(items, pagination);
    }

    private String normalize(String input) {
        return (input == null || input.trim().isEmpty()) ? null : input.trim();
    }

    private AnnouncementContext buildTaskLabelAnnouncementContext(Task task, Label label, UUID actorId, User actor,
            boolean assigned) {
        String actorName = resolveActorName(actor);
        String projectName = resolveProjectName(task);
        String taskTitle = resolveTaskTitle(task);
        String labelName = resolveLabelName(label);

        return AnnouncementContext.builder()
                .actionType(assigned ? ActionType.TASK_LABEL_ASSIGNED : ActionType.TASK_LABEL_UNASSIGNED)
                .entityType(EntityType.TASK)
                .entityId(task != null ? task.getId() : null)
                .actorId(actorId)
                .actorName(actorName)
                .projectName(projectName)
                .taskTitle(taskTitle)
                .labelName(labelName)
                .oldData(assigned ? null : buildTaskLabelSnapshot(label))
                .newData(assigned ? buildTaskLabelSnapshot(label) : null)
                .description(actorName + " " + (assigned ? "assigned" : "removed")
                        + " label '" + labelName + "' on task '" + taskTitle
                        + IN_PROJECT_CONTEXT + projectName + "'.")
                .build();
    }

    private AnnouncementContext buildTaskCreateAnnouncementContext(Task task, User actor) {
        String actorName = resolveActorName(actor);
        String projectName = resolveProjectName(task);
        String taskTitle = resolveTaskTitle(task);

        return AnnouncementContext.builder()
                .actionType(ActionType.TASK_CREATED)
                .entityType(EntityType.TASK)
                .entityId(task != null ? task.getId() : null)
                .actorId(actor != null ? actor.getId() : null)
                .actorName(actorName)
                .projectName(projectName)
                .taskTitle(taskTitle)
                .newData(buildTaskSnapshot(task))
                .description(actorName + " created task '" + taskTitle + IN_PROJECT_CONTEXT + projectName + "'.")
                .build();
    }

    private AnnouncementContext buildTaskUpdateAnnouncementContext(Task task, Map<String, Object> oldData, User actor) {
        String actorName = resolveActorName(actor);
        String projectName = resolveProjectName(task);
        String taskTitle = resolveTaskTitle(task);

        return AnnouncementContext.builder()
                .actionType(ActionType.TASK_UPDATED)
                .entityType(EntityType.TASK)
                .entityId(task != null ? task.getId() : null)
                .actorId(actor != null ? actor.getId() : null)
                .actorName(actorName)
                .projectName(projectName)
                .taskTitle(taskTitle)
                .oldData(oldData)
                .newData(buildTaskSnapshot(task))
                .description(actorName + " updated task '" + taskTitle + IN_PROJECT_CONTEXT + projectName + "'.")
                .build();
    }

    private AnnouncementContext buildTaskDeleteAnnouncementContext(Task task, Map<String, Object> oldData, User actor) {
        String actorName = resolveActorName(actor);
        String projectName = resolveProjectName(task);
        String taskTitle = resolveTaskTitle(task);

        return AnnouncementContext.builder()
                .actionType(ActionType.TASK_DELETED)
                .entityType(EntityType.TASK)
                .entityId(task != null ? task.getId() : null)
                .actorId(actor != null ? actor.getId() : null)
                .actorName(actorName)
                .projectName(projectName)
                .taskTitle(taskTitle)
                .oldData(oldData)
                .newData(buildTaskSnapshot(task))
                .description(actorName + " deleted task '" + taskTitle + IN_PROJECT_CONTEXT + projectName + "'.")
                .build();
    }

    private AnnouncementContext buildTaskAssignmentAnnouncementContext(Task task, ProjectMember projectMember,
            User actor, boolean assigned) {
        String actorName = resolveActorName(actor);
        String projectName = resolveProjectName(task);
        String taskTitle = resolveTaskTitle(task);
        String assigneeName = resolveProjectMemberName(projectMember);

        String description = assigned
                ? actorName + " assigned member '" + assigneeName + "' to task '" + taskTitle + IN_PROJECT_CONTEXT
                        + projectName + "'."
                : actorName + " removed member '" + assigneeName + "' from task '" + taskTitle + IN_PROJECT_CONTEXT
                        + projectName + "'.";

        return AnnouncementContext.builder()
                .actionType(assigned ? ActionType.TASK_ASSIGNED : ActionType.TASK_UNASSIGNED)
                .entityType(EntityType.TASK)
                .entityId(task != null ? task.getId() : null)
                .actorId(actor != null ? actor.getId() : null)
                .actorName(actorName)
                .projectName(projectName)
                .taskTitle(taskTitle)
                .oldData(assigned ? null : buildTaskAssignmentSnapshot(projectMember))
                .newData(assigned ? buildTaskAssignmentSnapshot(projectMember) : null)
                .description(description)
                .build();
    }

    private Map<String, Object> buildTaskSnapshot(Task task) {
        Map<String, Object> snapshot = new LinkedHashMap<>();

        if (task == null) {
            return snapshot;
        }

        put(snapshot, "taskId", task.getId(), Object::toString);
        putNonBlank(snapshot, "title", task.getTitle());
        putNonBlank(snapshot, "description", task.getDescription());

        put(snapshot, "priority", task.getPriority(), Enum::name);
        put(snapshot, "status", task.getStatus(), Enum::name);

        put(snapshot, "startDate", task.getStartDate(), Object::toString);
        put(snapshot, "dueDate", task.getDueDate(), Object::toString);

        put(snapshot, "estimatedEffortMinutes", task.getEstimatedEffortMinutes());
        put(snapshot, "actualEffortMinutes", task.getActualEffortMinutes());

        put(snapshot, "deletedAt", task.getDeletedAt(), Object::toString);

        put(snapshot,
                "projectId",
                task.getProject() != null ? task.getProject().getId() : null,
                Object::toString);

        put(snapshot,
                "parentTaskId",
                task.getParentTask() != null ? task.getParentTask().getId() : null,
                Object::toString);

        return snapshot;
    }

    private <T> void put(Map<String, Object> map, String key, T value) {
        if (value != null) {
            map.put(key, value);
        }
    }

    private <T> void put(
            Map<String, Object> map,
            String key,
            T value,
            Function<T, Object> mapper) {
        if (value != null) {
            map.put(key, mapper.apply(value));
        }
    }

    private void putNonBlank(Map<String, Object> map, String key, String value) {
        if (value != null && !value.isBlank()) {
            map.put(key, value.trim());
        }
    }

    private Map<String, Object> buildTaskAssignmentSnapshot(ProjectMember projectMember) {
        Map<String, Object> snapshot = new LinkedHashMap<>();

        if (projectMember == null) {
            return snapshot;
        }

        if (projectMember.getId() != null) {
            snapshot.put("projectMemberId", projectMember.getId().toString());
        }

        if (projectMember.getUser() != null) {
            if (projectMember.getUser().getId() != null) {
                snapshot.put("userId", projectMember.getUser().getId().toString());
            }

            if (projectMember.getUser().getEmail() != null && !projectMember.getUser().getEmail().isBlank()) {
                snapshot.put("assigneeEmail", projectMember.getUser().getEmail().trim());
            }
        }

        snapshot.put("assigneeName", resolveProjectMemberName(projectMember));

        if (projectMember.getRole() != null) {
            snapshot.put("role", projectMember.getRole().name());
        }

        return snapshot;
    }

    private Map<String, Object> buildTaskLabelSnapshot(Label label) {
        Map<String, Object> snapshot = new LinkedHashMap<>();

        if (label != null && label.getId() != null) {
            snapshot.put("labelId", label.getId().toString());
        }

        if (label != null && label.getName() != null && !label.getName().isBlank()) {
            snapshot.put("labelName", label.getName().trim());
        }

        return snapshot;
    }

    private String resolveTaskTitle(Task task) {
        if (task != null && task.getTitle() != null && !task.getTitle().isBlank()) {
            return task.getTitle().trim();
        }

        return "task";
    }

    private String resolveLabelName(Label label) {
        if (label != null && label.getName() != null && !label.getName().isBlank()) {
            return label.getName().trim();
        }

        return "label";
    }

    private String resolveProjectName(Task task) {
        if (task == null) {
            return DEFAULT_PROJECT_NAME;
        }

        Project project = task.getProject();
        if (project == null) {
            return DEFAULT_PROJECT_NAME;
        }

        String projectName = project.getName();
        if (projectName == null) {
            return DEFAULT_PROJECT_NAME;
        }

        if (projectName.isBlank()) {
            return DEFAULT_PROJECT_NAME;
        }

        return projectName.trim();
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

    private String resolveProjectMemberName(ProjectMember projectMember) {
        if (projectMember == null || projectMember.getUser() == null) {
            return "member";
        }

        User user = projectMember.getUser();

        if (user.getFullName() != null && !user.getFullName().isBlank()) {
            return user.getFullName().trim();
        }

        if (user.getUsername() != null && !user.getUsername().isBlank()) {
            return user.getUsername().trim();
        }

        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            return user.getEmail().trim();
        }

        return "member";
    }

    private User resolveCurrentUserOrThrow() {
        UUID currentUserId = securityUtil.getCurrentUserIdFromToken();

        return userRepository.findById(currentUserId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));
    }

    private TaskSearchResponse.TaskItem toItem(Task task) {
        return TaskSearchResponse.TaskItem.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .status(task.getStatus())
                .startDate(task.getStartDate())
                .dueDate(task.getDueDate())
                .build();
    }

    @Override
    public TaskDetailResponse getDetail(UUID taskId) {

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND));

        List<SubTaskResponse> subtasks = task.getSubtasks() == null
                ? List.of()
                : task.getSubtasks().stream()
                        .map(st -> SubTaskResponse.builder()
                                .id(st.getId())
                                .title(st.getTitle())
                                .status(st.getStatus())
                                .build())
                        .toList();

        return TaskDetailResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .priority(task.getPriority().name())
                .status(task.getStatus().name())
                .startDate(task.getStartDate())
                .dueDate(task.getDueDate())
                .estimatedEffortMinutes(task.getEstimatedEffortMinutes())
                .actualEffortMinutes(task.getActualEffortMinutes())
                .createdAt(task.getCreatedAt())
                .subtasks(subtasks)
                .build();
    }

    @Override
    @AnnouncementTrigger(ActionType.TASK_CREATED)
    public TaskResponse create(UUID projectId, TaskRequest request) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new BusinessException(ProjectErrorCode.PROJECT_NOT_FOUND));

        User user = resolveCurrentUserOrThrow();

        Task task = new Task();
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setPriority(request.getPriority());
        task.setStatus(request.getStatus());
        task.setStartDate(request.getStartDate());
        task.setDueDate(request.getDueDate());
        task.setCreatedBy(user);
        task.setCreatedAt(OffsetDateTime.now());
        task.setEstimatedEffortMinutes(request.getEstimatedEffortMinutes());
        task.setProject(project);

        if (request.getParentId() != null) {
            Task parentTask = taskRepository.findById(request.getParentId())
                    .orElseThrow(() -> new BusinessException(TaskErrorCode.PARENT_TASK_NOT_FOUND));

            if (parentTask.getProject() == null ||
                    !parentTask.getProject().getId().equals(project.getId())) {
                throw new BusinessException(TaskErrorCode.TASK_PROJECT_MISMATCH);
            }

            task.setParentTask(parentTask);
        }

        taskRepository.save(task);

        announcementContextHolder.set(buildTaskCreateAnnouncementContext(task, user));

        return TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .priority(task.getPriority())
                .status(task.getStatus())
                .startDate(task.getStartDate())
                .dueDate(task.getDueDate())
                .build();
    }

    @Override
    @AnnouncementTrigger(ActionType.TASK_UPDATED)
    public TaskResponse update(UUID taskId, TaskRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND));
        Map<String, Object> oldData = buildTaskSnapshot(task);
        User user = resolveCurrentUserOrThrow();

        applyTaskUpdates(task, request, user);
        task.setUpdatedBy(user);
        task.setUpdatedAt(OffsetDateTime.now());
        taskRepository.save(task);

        announcementContextHolder.set(buildTaskUpdateAnnouncementContext(task, oldData, user));

        return TaskResponse.builder()
                .id(task.getId())
                .title(task.getTitle())
                .description(task.getDescription())
                .priority(task.getPriority())
                .status(task.getStatus())
                .startDate(task.getStartDate())
                .dueDate(task.getDueDate())
                .estimatedEffortMinutes(task.getEstimatedEffortMinutes())
                .actualEffortMinutes(task.getActualEffortMinutes())
                .build();
    }

    private void applyTaskUpdates(Task task, TaskRequest request, User user) {
        applyBasicTaskFields(task, request);
        applyTaskStatusUpdate(task, request, user);
        applyTaskSchedulingFields(task, request);
    }

    private void applyBasicTaskFields(Task task, TaskRequest request) {
        if (request.getTitle() != null) {
            task.setTitle(request.getTitle());
        }

        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }

        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
    }

    private void applyTaskStatusUpdate(Task task, TaskRequest request, User user) {
        if (request.getStatus() == null || request.getStatus().equals(task.getStatus())) {
            return;
        }

        TaskStatus oldStatus = task.getStatus();
        task.setStatus(request.getStatus());

        if (request.getStatus().equals(TaskStatus.DONE)) {
            sendTaskStatusUpdateEmail(task, oldStatus, user);
            refreshTaskActualEffort(task);
        }
    }

    private void sendTaskStatusUpdateEmail(Task task, TaskStatus oldStatus, User user) {
        List<String> recipients = projectMemberRepository
                .findMemberEmailsByProjectId(task.getProject().getId());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("pmName", task.getProject().getName());
        payload.put("memberName", resolveActorName(user));
        payload.put("taskName", task.getTitle());
        payload.put("oldStatus", oldStatus.toString());
        payload.put("newStatus", task.getStatus().toString());
        payload.put("updateTime", OffsetDateTime.now().toString());
        payload.put("projectDashboardUrl", "TESTING");

        SendEmailRequest sendEmailRequest = new SendEmailRequest(EmailType.TASK_STATUS_UPDATE, payload, recipients);
        try {
            notificationService.sendEmail(sendEmailRequest);
        } catch (Exception e) {
            ExceptionLogHelper.errorRootCause(log, e, "Failed to send update task email");
        }
    }

    private void refreshTaskActualEffort(Task task) {
        if (task.getParentTask() == null) {
            List<Task> subtasks = Optional.ofNullable(task.getSubtasks())
                    .orElse(List.of());

            int total = subtasks.stream()
                    .map(Task::getActualEffortMinutes)
                    .filter(Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .sum();

            task.setActualEffortMinutes(total);
            return;
        }

        if (task.getStartDate() != null) {
            int oldActual = task.getActualEffortMinutes() == null
                    ? 0
                    : task.getActualEffortMinutes();

            long minutes = Duration.between(
                    task.getStartDate(),
                    OffsetDateTime.now()).toMinutes();

            task.setActualEffortMinutes(oldActual + (int) minutes);
        }
    }

    private void applyTaskSchedulingFields(Task task, TaskRequest request) {
        OffsetDateTime startDate = request.getStartDate() != null ? request.getStartDate() : task.getStartDate();
        OffsetDateTime dueDate = request.getDueDate() != null ? request.getDueDate() : task.getDueDate();

        DateTimeRangeValidator.validateRange(startDate, dueDate, TaskErrorCode.INVALID_DATE_RANGE);

        if (request.getStartDate() != null) {
            task.setStartDate(request.getStartDate());
        }

        if (request.getDueDate() != null) {
            task.setDueDate(request.getDueDate());
        }

        if (request.getEstimatedEffortMinutes() != null) {
            task.setEstimatedEffortMinutes(request.getEstimatedEffortMinutes());
        }
    }

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.TASK_DELETED)
    public void delete(UUID taskId) {
        Task task = taskRepository.findByIdAndDeletedAtIsNull(taskId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND));
        Map<String, Object> oldData = buildTaskSnapshot(task);

        task.setDeletedAt(OffsetDateTime.now());
        taskRepository.save(task);

        User user = resolveCurrentUserOrThrow();
        announcementContextHolder.set(buildTaskDeleteAnnouncementContext(task, oldData, user));
    }

    @Override
    @AnnouncementTrigger(ActionType.TASK_ASSIGNED)
    public TaskAssignmentDTO createAssignment(UUID taskId, TaskAssignmentRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND));

        ProjectMember projectMember = projectMemberRepository.findById(request.getProjectMemberId())
                .orElseThrow(() -> new BusinessException(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));

        // check duplicate
        boolean exists = taskAssignmentRepository
                .existsByTaskIdAndProjectMemberId(taskId, request.getProjectMemberId());

        if (exists) {
            throw new BusinessException(TaskErrorCode.ALREADY_ASSIGNED);
        }

        User user = resolveCurrentUserOrThrow();

        TaskAssignment ta = new TaskAssignment();

        TaskAssignmentId id = new TaskAssignmentId();
        id.setTaskId(task.getId());
        id.setProjectMemberId(projectMember.getId());

        ta.setId(id);
        ta.setTask(task);
        ta.setProjectMember(projectMember);

        taskAssignmentRepository.save(ta);

        List<String> recipients = List.of(projectMember.getUser().getEmail());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("memberName", resolveActorName(user));
        payload.put("taskName", task.getTitle());
        payload.put("projectName", task.getProject().getName());
        payload.put("dueDate", task.getDueDate().toString());
        payload.put("taskDescription", task.getDescription());
        payload.put("taskUrl", "TESTING");

        SendEmailRequest sendEmailRequest = new SendEmailRequest(EmailType.TASK_ASSIGNMENT, payload, recipients);
        try {
            notificationService.sendEmail(sendEmailRequest);
        } catch (Exception e) {
            ExceptionLogHelper.errorRootCause(log, e, "Failed to send task assignment email");
        }

        announcementContextHolder.set(buildTaskAssignmentAnnouncementContext(task, projectMember, user, true));

        return TaskAssignmentDTO.builder()
                .taskId(taskId)
                .projectMemberId(projectMember.getId())
                .build();
    }

    @Override
    public TaskAssignmentDTO updateAssignment(UUID taskId, TaskAssignmentRequest request) {
        TaskAssignment assignment = taskAssignmentRepository
                .findByTaskIdAndProjectMemberId(taskId, request.getProjectMemberId())
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND_ASSIGNMENT));

        ProjectMember newProjectMember = projectMemberRepository.findById(request.getNewAssignmentId())
                .orElseThrow(() -> new BusinessException(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));

        if (!assignment.getProjectMember().getId().equals(newProjectMember.getId())) {
            boolean exists = taskAssignmentRepository
                    .existsByTaskIdAndProjectMemberId(taskId, newProjectMember.getId());

            if (exists) {
                throw new BusinessException(TaskErrorCode.ALREADY_ASSIGNED);
            }

            taskAssignmentRepository.delete(assignment);

            TaskAssignment newAssignment = new TaskAssignment();

            TaskAssignmentId id = new TaskAssignmentId();
            id.setTaskId(assignment.getTask().getId());
            id.setProjectMemberId(newProjectMember.getId());

            newAssignment.setId(id);
            newAssignment.setTask(assignment.getTask());
            newAssignment.setProjectMember(newProjectMember);

            taskAssignmentRepository.save(newAssignment);
        }

        return TaskAssignmentDTO.builder()
                .taskId(taskId)
                .projectMemberId(newProjectMember.getId())
                .build();
    }

    @Override
    @Transactional
    @AnnouncementTrigger(ActionType.TASK_UNASSIGNED)
    public void deleteAssignment(UUID taskId, UUID projectMemberId) {
        TaskAssignment assignment = taskAssignmentRepository
                .findByTaskIdAndProjectMemberId(taskId, projectMemberId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND_ASSIGNMENT));

        User user = resolveCurrentUserOrThrow();
        Task task = assignment.getTask();
        ProjectMember projectMember = assignment.getProjectMember();

        taskAssignmentRepository.delete(assignment);

        announcementContextHolder.set(buildTaskAssignmentAnnouncementContext(task, projectMember, user, false));
    }

    @Override
    public TaskAssignmentResponse getTaskAssignments(UUID taskId) {

        if (!taskRepository.existsById(taskId)) {
            throw new BusinessException(TaskErrorCode.NOT_FOUND);
        }

        List<TaskAssignment> assignments = taskAssignmentRepository.findByTaskId(taskId);

        if (assignments.isEmpty() && !taskRepository.existsById(taskId)) {
            throw new BusinessException(TaskErrorCode.NOT_FOUND);
        }

        List<TaskAssignmentResponse.ProjectMemberDTO> members = assignments.stream()
                .map(a -> TaskAssignmentResponse.ProjectMemberDTO.builder()
                        .projectMemberId(a.getProjectMember().getId())
                        .fullname(a.getProjectMember().getUser().getFullName())
                        .build())
                .toList();

        return TaskAssignmentResponse.builder()
                .taskId(taskId)
                .projectMembers(members)
                .build();
    }

    @Override
    public List<LabelData> getLabelsByTaskId(UUID taskId) {

        // check task tồn tại
        if (!taskRepository.existsById(taskId)) {
            throw new BusinessException(TaskErrorCode.NOT_FOUND);
        }

        List<TaskLabel> taskLabels = taskLabelRepository.findByTaskId(taskId);

        return taskLabels.stream()
                .map(tl -> {
                    var label = tl.getLabel();

                    return LabelData.builder()
                            .id(label.getId())
                            .name(label.getName())
                            .colorCode(label.getColorCode())
                            .createdAt(label.getCreatedAt())
                            .build();
                })
                .toList();
    }
}
