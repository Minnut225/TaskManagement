package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.aop.AnnouncementContextHolder;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentDTO;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentRequest;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelUnassignRequest;
import sdc.taskmanagement.entity.Label;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.Task;
import sdc.taskmanagement.entity.TaskLabel;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.TaskErrorCode;
import sdc.taskmanagement.repository.LabelRepository;
import sdc.taskmanagement.repository.TaskLabelRepository;
import sdc.taskmanagement.repository.TaskRepository;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.impl.TaskServiceImpl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;

@ExtendWith(MockitoExtension.class)
class LabelAssignmentTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskLabelRepository taskLabelRepository;

    @Mock
    private LabelRepository labelRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AnnouncementContextHolder announcementContextHolder;

    @Mock
    private SecurityUtil securityUtil;

    @InjectMocks
    private TaskServiceImpl taskService;

    @Test
    void getLabelsByTaskId_fail_taskNotFound() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.existsById(taskId)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.getLabelsByTaskId(taskId));

        assertEquals(TaskErrorCode.NOT_FOUND, ex.getErrorCode());
        verify(taskLabelRepository, never()).findByTaskId(any());
    }

    @Test
    void getLabelsByTaskId_success_emptyList() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.existsById(taskId)).thenReturn(true);
        when(taskLabelRepository.findByTaskId(taskId)).thenReturn(List.of());

        List<LabelData> result = taskService.getLabelsByTaskId(taskId);

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    @Test
    void getLabelsByTaskId_success_withData() {
        UUID taskId = UUID.randomUUID();

        Label label = new Label();
        label.setId(UUID.randomUUID());
        label.setName("Bug");
        label.setColorCode("#FF0000");
        label.setCreatedAt(OffsetDateTime.now());

        TaskLabel taskLabel = new TaskLabel();
        taskLabel.setLabel(label);

        when(taskRepository.existsById(taskId)).thenReturn(true);
        when(taskLabelRepository.findByTaskId(taskId)).thenReturn(List.of(taskLabel));

        List<LabelData> result = taskService.getLabelsByTaskId(taskId);

        assertEquals(1, result.size());

        LabelData dto = result.get(0);

        assertEquals(label.getId(), dto.id());
        assertEquals("Bug", dto.name());
        assertEquals("#FF0000", dto.colorCode());
        assertNotNull(dto.createdAt());
    }

    @Test
    void assignLabel_fail_taskNotFound() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        TaskLabelAssignmentRequest request = new TaskLabelAssignmentRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.assignLabel(taskId, request));

        assertEquals(TaskErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void assignLabel_fail_labelNotFound() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        Task task = new Task();

        TaskLabelAssignmentRequest request = new TaskLabelAssignmentRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.assignLabel(taskId, request));

        assertEquals(TaskErrorCode.NOT_FOUND_LABEL, ex.getErrorCode());
    }

    @Test
    void assignLabel_fail_projectMismatch() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        Project taskProject = new Project();
        taskProject.setId(UUID.randomUUID());

        Project labelProject = new Project();
        labelProject.setId(UUID.randomUUID());

        Task task = new Task();
        task.setProject(taskProject);

        Label label = new Label();
        label.setProject(labelProject);

        TaskLabelAssignmentRequest request = new TaskLabelAssignmentRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.assignLabel(taskId, request));

        assertEquals(TaskErrorCode.LABEL_PROJECT_MISMATCH, ex.getErrorCode());
    }

    @Test
    void assignLabel_fail_alreadyAssigned() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        Project project = new Project();
        project.setId(projectId);

        Task task = new Task();
        task.setProject(project);

        Label label = new Label();
        label.setProject(project);

        TaskLabelAssignmentRequest request = new TaskLabelAssignmentRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(taskLabelRepository.existsByTask_IdAndLabel_Id(taskId, labelId)).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.assignLabel(taskId, request));

        assertEquals(TaskErrorCode.LABEL_ALREADY_ASSIGNED, ex.getErrorCode());
        verify(taskLabelRepository, never()).save(any());
    }

    @Test
    void assignLabel_success() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        Project project = new Project();
        project.setId(projectId);
        project.setName("Task Label Project");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Task Label");

        Label label = new Label();
        label.setId(labelId);
        label.setProject(project);
        label.setName("Bug");

        User actor = new User();
        actor.setId(actorId);
        actor.setFullName("Labeler User");

        TaskLabelAssignmentRequest request = new TaskLabelAssignmentRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(taskLabelRepository.existsByTask_IdAndLabel_Id(taskId, labelId)).thenReturn(false);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));
        when(taskLabelRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TaskLabelAssignmentDTO result = taskService.assignLabel(taskId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertNotNull(result);
        assertEquals(taskId, result.getTaskId());
        assertEquals(labelId, result.getLabelId());
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_LABEL_ASSIGNED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.entityId()).isEqualTo(taskId);
        assertThat(context.actorId()).isEqualTo(actorId);
        assertThat(context.actorName()).isEqualTo("Labeler User");
        assertThat(context.projectName()).isEqualTo("Task Label Project");
        assertThat(context.taskTitle()).isEqualTo("Task Label");
        assertThat(context.labelName()).isEqualTo("Bug");
        assertThat(context.oldData()).isNull();
        assertThat(context.newData()).containsEntry("labelId", labelId.toString());
    }

    @Test
    void assignLabel_fail_invalidInput_nullRequest() {
        UUID taskId = UUID.randomUUID();

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.assignLabel(taskId, null));

        assertEquals(TaskErrorCode.INVALID_INPUT, ex.getErrorCode());
    }

    @Test
    void assignLabel_fail_invalidInput_nullLabelId() {
        UUID taskId = UUID.randomUUID();

        TaskLabelAssignmentRequest request = new TaskLabelAssignmentRequest(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.assignLabel(taskId, request));

        assertEquals(TaskErrorCode.INVALID_INPUT, ex.getErrorCode());
    }

    @Test
    void unassignLabel_fail_taskNotFound() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        TaskLabelUnassignRequest request = new TaskLabelUnassignRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> taskService.unassignLabel(taskId, request));
    }

    @Test
    void unassignLabel_fail_invalidInput_nullRequest() {
        UUID taskId = UUID.randomUUID();

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.unassignLabel(taskId, null));

        assertEquals(TaskErrorCode.INVALID_INPUT, ex.getErrorCode());
    }

    @Test
    void unassignLabel_fail_invalidInput_nullLabelId() {
        UUID taskId = UUID.randomUUID();

        TaskLabelUnassignRequest request = new TaskLabelUnassignRequest(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.unassignLabel(taskId, request));

        assertEquals(TaskErrorCode.INVALID_INPUT, ex.getErrorCode());
    }

    @Test
    void unassignLabel_fail_labelNotFound() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        Task task = new Task();

        TaskLabelUnassignRequest request = new TaskLabelUnassignRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.unassignLabel(taskId, request));

        assertEquals(TaskErrorCode.NOT_FOUND_LABEL, ex.getErrorCode());
    }

    @Test
    void unassignLabel_fail_projectMismatch() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        Project taskProject = new Project();
        taskProject.setId(UUID.randomUUID());

        Project labelProject = new Project();
        labelProject.setId(UUID.randomUUID());

        Task task = new Task();
        task.setProject(taskProject);

        Label label = new Label();
        label.setProject(labelProject);

        TaskLabelUnassignRequest request = new TaskLabelUnassignRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.unassignLabel(taskId, request));

        assertEquals(TaskErrorCode.LABEL_PROJECT_MISMATCH, ex.getErrorCode());
    }

    @Test
    void unassignLabel_fail_notAssigned() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        Project project = new Project();
        project.setId(projectId);

        Task task = new Task();
        task.setProject(project);

        Label label = new Label();
        label.setId(labelId);
        label.setProject(project);

        TaskLabelUnassignRequest request = new TaskLabelUnassignRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(taskLabelRepository.existsByTask_IdAndLabel_Id(taskId, labelId)).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.unassignLabel(taskId, request));

        assertEquals(TaskErrorCode.LABEL_NOT_ASSIGNED, ex.getErrorCode());
        verify(taskLabelRepository, never()).deleteByTask_IdAndLabel_Id(any(), any());
    }

    @Test
    void unassignLabel_success() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        Project project = new Project();
        project.setId(projectId);
        project.setName("Label Project");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Label Task");

        Label label = new Label();
        label.setId(labelId);
        label.setProject(project);
        label.setName("Urgent");

        User actor = new User();
        actor.setId(actorId);
        actor.setFullName("Label Remover");

        TaskLabelUnassignRequest request = new TaskLabelUnassignRequest(labelId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(taskLabelRepository.existsByTask_IdAndLabel_Id(taskId, labelId)).thenReturn(true);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));

        assertDoesNotThrow(() -> taskService.unassignLabel(taskId, request));
        AnnouncementContext context = captureAnnouncementContext();

        verify(taskLabelRepository).deleteByTask_IdAndLabel_Id(taskId, labelId);
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_LABEL_UNASSIGNED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.entityId()).isEqualTo(taskId);
        assertThat(context.actorId()).isEqualTo(actorId);
        assertThat(context.actorName()).isEqualTo("Label Remover");
        assertThat(context.projectName()).isEqualTo("Label Project");
        assertThat(context.taskTitle()).isEqualTo("Label Task");
        assertThat(context.labelName()).isEqualTo("Urgent");
        assertThat(context.oldData()).containsEntry("labelId", labelId.toString());
        assertThat(context.newData()).isNull();
    }

    @Test
    void privateHelpers_coverNormalizeAndNullTaskAnnouncement() throws Exception {
        assertEquals(null, invokePrivateString("normalize", String.class, null));
        assertEquals(null, invokePrivateString("normalize", String.class, "  "));
        assertEquals("value", invokePrivateString("normalize", String.class, " value "));

        AnnouncementContext context = invokePrivateObject(
                "buildTaskLabelAnnouncementContext",
                new Class<?>[]{Task.class, Label.class, UUID.class, User.class, boolean.class},
                null,
                null,
                UUID.randomUUID(),
                null,
                true);

        assertEquals(null, context.entityId());
    }

        @Test
        void privateHelpers_coverContextBuilderFallbacks() throws Exception {
        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName(" ");

        Task blankTask = new Task();
        blankTask.setId(UUID.randomUUID());
        blankTask.setTitle(" ");
        blankTask.setDescription(" ");
        blankTask.setProject(project);

        Label blankLabel = new Label();
        blankLabel.setId(UUID.randomUUID());
        blankLabel.setName(" ");
        blankLabel.setProject(project);

        User blankActor = new User();
        blankActor.setFullName(" ");
        blankActor.setEmail(" ");
        blankActor.setUsername(" ");

        ProjectMember emptyMember = new ProjectMember();
        emptyMember.setUser(new User());

        assertEquals(null, invokePrivateString("normalize", String.class, null));
        assertEquals(null, invokePrivateString("normalize", String.class, "  "));
        assertEquals("value", invokePrivateString("normalize", String.class, " value "));

        AnnouncementContext context = invokePrivateObject(
            "buildTaskLabelAnnouncementContext",
            new Class<?>[]{Task.class, Label.class, UUID.class, User.class, boolean.class},
            null,
            null,
            UUID.randomUUID(),
            null,
            true);

        assertThat(context.entityId()).isNull();

        assertNotNull(invokePrivateObject(
            "buildTaskCreateAnnouncementContext",
            new Class<?>[]{Task.class, User.class},
            blankTask,
            blankActor));

        assertNotNull(invokePrivateObject(
            "buildTaskUpdateAnnouncementContext",
            new Class<?>[]{Task.class, Map.class, User.class},
            blankTask,
            new java.util.LinkedHashMap<>(),
            blankActor));

        assertNotNull(invokePrivateObject(
            "buildTaskDeleteAnnouncementContext",
            new Class<?>[]{Task.class, Map.class, User.class},
            blankTask,
            new java.util.LinkedHashMap<>(),
            blankActor));

        assertNotNull(invokePrivateObject(
            "buildTaskAssignmentAnnouncementContext",
            new Class<?>[]{Task.class, ProjectMember.class, User.class, boolean.class},
            blankTask,
            emptyMember,
            blankActor,
            false));

        assertNotNull(invokePrivateObject(
            "buildTaskLabelAnnouncementContext",
            new Class<?>[]{Task.class, Label.class, UUID.class, User.class, boolean.class},
            blankTask,
            blankLabel,
            UUID.randomUUID(),
            blankActor,
            false));

        assertNotNull(invokePrivateObject(
            "buildTaskCreateAnnouncementContext",
            new Class<?>[]{Task.class, User.class},
            null,
            null));

        assertNotNull(invokePrivateObject(
            "buildTaskUpdateAnnouncementContext",
            new Class<?>[]{Task.class, Map.class, User.class},
            null,
            new java.util.LinkedHashMap<>(),
            null));

        assertNotNull(invokePrivateObject(
            "buildTaskDeleteAnnouncementContext",
            new Class<?>[]{Task.class, Map.class, User.class},
            null,
            new java.util.LinkedHashMap<>(),
            null));

        assertNotNull(invokePrivateObject(
            "buildTaskAssignmentAnnouncementContext",
            new Class<?>[]{Task.class, ProjectMember.class, User.class, boolean.class},
            null,
            null,
            null,
            true));

        assertNotNull(invokePrivateObject(
            "buildTaskLabelAnnouncementContext",
            new Class<?>[]{Task.class, Label.class, UUID.class, User.class, boolean.class},
            null,
            null,
            UUID.randomUUID(),
            null,
            true));
        }

        @Test
        void privateHelpers_coverSnapshotFallbackBranches() throws Exception {
        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName(" ");

        Task blankTask = new Task();
        blankTask.setId(UUID.randomUUID());
        blankTask.setTitle(" ");
        blankTask.setDescription(" ");
        blankTask.setProject(project);

        Label blankLabel = new Label();
        blankLabel.setId(null);
        blankLabel.setName(" ");
        blankLabel.setProject(project);

        User memberUser = new User();
        memberUser.setId(null);
        memberUser.setFullName(" ");
        memberUser.setEmail(" member@example.com ");
        memberUser.setUsername(" member-user ");

        User blankEmailMemberUser = new User();
        blankEmailMemberUser.setId(null);
        blankEmailMemberUser.setFullName(" ");
        blankEmailMemberUser.setEmail(" ");
        blankEmailMemberUser.setUsername(" ");

        ProjectMember emptyMember = new ProjectMember();
        emptyMember.setId(null);
        emptyMember.setUser(new User());

        ProjectMember memberWithUser = new ProjectMember();
        memberWithUser.setId(null);
        memberWithUser.setUser(memberUser);

        ProjectMember memberWithoutRole = new ProjectMember();
        memberWithoutRole.setId(UUID.randomUUID());
        memberWithoutRole.setUser(memberUser);

        ProjectMember memberWithRole = new ProjectMember();
        memberWithRole.setId(UUID.randomUUID());
        memberWithRole.setUser(memberUser);
        memberWithRole.setRole(sdc.taskmanagement.enums.ProjectMemberRole.MEMBER);

        ProjectMember userNullMember = new ProjectMember();
        userNullMember.setId(null);
        userNullMember.setUser(null);

        ProjectMember blankEmailAssignmentMember = new ProjectMember();
        blankEmailAssignmentMember.setId(null);
        blankEmailAssignmentMember.setUser(blankEmailMemberUser);

        Map<String, Object> nullSnapshot = invokePrivateObject(
            "buildTaskSnapshot",
            new Class<?>[]{Task.class},
            (Object) null);
        assertEquals(0, nullSnapshot.size());

        Map<String, Object> blankSnapshot = invokePrivateObject(
            "buildTaskSnapshot",
            new Class<?>[]{Task.class},
            blankTask);
        assertNotNull(blankSnapshot);

        Map<String, Object> nullTitleSnapshot = invokePrivateObject(
            "buildTaskSnapshot",
            new Class<?>[]{Task.class},
            new Task() {{
                setId(UUID.randomUUID());
                setTitle(null);
                setDescription("desc");
                setProject(new Project() {{
                setId(UUID.randomUUID());
                setName(null);
                }});
            }});
        assertNotNull(nullTitleSnapshot);

        Map<String, Object> emptyAssignmentSnapshot = invokePrivateObject(
            "buildTaskAssignmentSnapshot",
            new Class<?>[]{ProjectMember.class},
            emptyMember);
        assertNotNull(emptyAssignmentSnapshot);

        Map<String, Object> nullAssignmentSnapshot = invokePrivateObject(
            "buildTaskAssignmentSnapshot",
            new Class<?>[]{ProjectMember.class},
            (Object) null);
        assertEquals(0, nullAssignmentSnapshot.size());

        Map<String, Object> userNullAssignmentSnapshot = invokePrivateObject(
            "buildTaskAssignmentSnapshot",
            new Class<?>[]{ProjectMember.class},
            userNullMember);
        assertNotNull(userNullAssignmentSnapshot);

        Map<String, Object> roleAssignmentSnapshot = invokePrivateObject(
            "buildTaskAssignmentSnapshot",
            new Class<?>[]{ProjectMember.class},
            memberWithRole);
        assertNotNull(roleAssignmentSnapshot);

        Map<String, Object> blankEmailAssignmentSnapshot = invokePrivateObject(
            "buildTaskAssignmentSnapshot",
            new Class<?>[]{ProjectMember.class},
            blankEmailAssignmentMember);
        assertNotNull(blankEmailAssignmentSnapshot);

        Map<String, Object> populatedAssignmentSnapshot = invokePrivateObject(
            "buildTaskAssignmentSnapshot",
            new Class<?>[]{ProjectMember.class},
            memberWithUser);
        assertNotNull(populatedAssignmentSnapshot);

        Map<String, Object> nullLabelSnapshot = invokePrivateObject(
            "buildTaskLabelSnapshot",
            new Class<?>[]{Label.class},
            (Object) null);
        assertEquals(0, nullLabelSnapshot.size());

        Map<String, Object> blankLabelSnapshot = invokePrivateObject(
            "buildTaskLabelSnapshot",
            new Class<?>[]{Label.class},
            blankLabel);
        assertNotNull(blankLabelSnapshot);

        Map<String, Object> nullNameLabelSnapshot = invokePrivateObject(
            "buildTaskLabelSnapshot",
            new Class<?>[]{Label.class},
            new Label() {{
                setId(UUID.randomUUID());
                setName(null);
                setProject(project);
            }});
        assertNotNull(nullNameLabelSnapshot);

        Map<String, Object> validLabelSnapshot = invokePrivateObject(
            "buildTaskLabelSnapshot",
            new Class<?>[]{Label.class},
            new Label() {{
                setId(UUID.randomUUID());
                setName(" label-valid ");
                setProject(project);
            }});
        assertNotNull(validLabelSnapshot);

        memberWithoutRole.setRole(null);
        assertNotNull(invokePrivateObject(
            "buildTaskAssignmentSnapshot",
            new Class<?>[]{ProjectMember.class},
            memberWithoutRole));
        }

        @Test
        void privateHelpers_coverResolverFallbackBranches() throws Exception {
        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName(" ");

        Task blankTask = new Task();
        blankTask.setId(UUID.randomUUID());
        blankTask.setTitle(" ");
        blankTask.setDescription(" ");
        blankTask.setProject(project);

        Task taskWithNullTitle = new Task();
        taskWithNullTitle.setId(UUID.randomUUID());
        taskWithNullTitle.setTitle(null);
        taskWithNullTitle.setDescription("desc");
        taskWithNullTitle.setProject(new Project() {{
            setId(UUID.randomUUID());
            setName(null);
        }});

        Task taskWithNullProject = new Task();
        taskWithNullProject.setId(UUID.randomUUID());
        taskWithNullProject.setTitle("task-null-project");
        taskWithNullProject.setDescription("desc");
        taskWithNullProject.setProject(null);

        Project emptyNameProject = new Project();
        emptyNameProject.setId(UUID.randomUUID());
        emptyNameProject.setName("");

        Project nullProjectTaskProject = new Project();
        nullProjectTaskProject.setId(UUID.randomUUID());
        nullProjectTaskProject.setName("project-null-name");

        Task taskWithEmptyProjectName = new Task();
        taskWithEmptyProjectName.setId(UUID.randomUUID());
        taskWithEmptyProjectName.setTitle("task-empty-project-name");
        taskWithEmptyProjectName.setDescription("desc");
        taskWithEmptyProjectName.setProject(emptyNameProject);

        Task taskWithNullProjectName = new Task();
        taskWithNullProjectName.setId(UUID.randomUUID());
        taskWithNullProjectName.setTitle("task-null-project-name");
        taskWithNullProjectName.setDescription("desc");
        taskWithNullProjectName.setProject(nullProjectTaskProject);

        Task directNullProjectTask = new Task();
        directNullProjectTask.setId(UUID.randomUUID());
        directNullProjectTask.setProject(null);

        Label blankLabel = new Label();
        blankLabel.setId(null);
        blankLabel.setName(" ");
        blankLabel.setProject(project);

        Label labelWithNullName = new Label();
        labelWithNullName.setId(UUID.randomUUID());
        labelWithNullName.setName(null);
        labelWithNullName.setProject(project);

        User blankActor = new User();
        blankActor.setFullName(" ");
        blankActor.setEmail(" ");
        blankActor.setUsername(" ");

        User nullFieldsActor = new User();
        nullFieldsActor.setFullName(null);
        nullFieldsActor.setEmail(null);
        nullFieldsActor.setUsername(null);

        User emailOnlyActor = new User();
        emailOnlyActor.setFullName(null);
        emailOnlyActor.setEmail(" actor-email@example.com ");
        emailOnlyActor.setUsername(null);

        User usernameOnlyActor = new User();
        usernameOnlyActor.setFullName(null);
        usernameOnlyActor.setEmail(null);
        usernameOnlyActor.setUsername(" actor-username ");

        User memberUser = new User();
        memberUser.setFullName(" ");
        memberUser.setEmail(" member@example.com ");
        memberUser.setUsername(" member-user ");

        User emailOnlyMemberUser = new User();
        emailOnlyMemberUser.setFullName(" ");
        emailOnlyMemberUser.setEmail(" member-email@example.com ");
        emailOnlyMemberUser.setUsername(" ");

        User blankEmailMemberUser = new User();
        blankEmailMemberUser.setFullName(" ");
        blankEmailMemberUser.setEmail(" ");
        blankEmailMemberUser.setUsername(" ");

        ProjectMember emptyMember = new ProjectMember();
        emptyMember.setId(null);
        emptyMember.setUser(new User());

        ProjectMember memberWithUser = new ProjectMember();
        memberWithUser.setId(null);
        memberWithUser.setUser(memberUser);

        ProjectMember emailOnlyMember = new ProjectMember();
        emailOnlyMember.setId(null);
        emailOnlyMember.setUser(emailOnlyMemberUser);

        ProjectMember blankEmailMember = new ProjectMember();
        blankEmailMember.setId(null);
        blankEmailMember.setUser(blankEmailMemberUser);

        ProjectMember userNullMember = new ProjectMember();
        userNullMember.setId(null);
        userNullMember.setUser(null);

        assertEquals("task", invokePrivateString("resolveTaskTitle", Task.class, blankTask));
        assertEquals("task", invokePrivateString("resolveTaskTitle", Task.class, taskWithNullTitle));
        assertEquals("label", invokePrivateString("resolveLabelName", Label.class, blankLabel));
        assertEquals("label", invokePrivateString("resolveLabelName", Label.class, labelWithNullName));
        assertEquals("project", invokePrivateString("resolveProjectName", Task.class, blankTask));
        assertEquals("project", invokePrivateString("resolveProjectName", Task.class, taskWithNullProject));
        assertEquals("project", invokePrivateString("resolveProjectName", Task.class, taskWithNullTitle));
        assertEquals("project", invokePrivateString("resolveProjectName", Task.class, taskWithEmptyProjectName));
        assertEquals("project-null-name", invokePrivateString("resolveProjectName", Task.class, taskWithNullProjectName));
        assertEquals("project", invokePrivateString("resolveProjectName", Task.class, directNullProjectTask));
        assertEquals("A member", invokePrivateString("resolveActorName", User.class, blankActor));
        assertEquals("A member", invokePrivateString("resolveActorName", User.class, nullFieldsActor));
        assertEquals("actor-email@example.com", invokePrivateString("resolveActorName", User.class, emailOnlyActor));
        assertEquals("actor-username", invokePrivateString("resolveActorName", User.class, usernameOnlyActor));
        assertEquals("member", invokePrivateString("resolveProjectMemberName", ProjectMember.class, emptyMember));
        assertEquals("member-user", invokePrivateString("resolveProjectMemberName", ProjectMember.class, memberWithUser));
        assertEquals("member-email@example.com", invokePrivateString("resolveProjectMemberName", ProjectMember.class, emailOnlyMember));
        assertEquals("member", invokePrivateString("resolveProjectMemberName", ProjectMember.class, blankEmailMember));
        assertEquals("member", invokePrivateString("resolveProjectMemberName", ProjectMember.class, userNullMember));
        assertEquals("project", (String) invokePrivateObject(
            "resolveProjectName",
            new Class<?>[]{Task.class},
            (Object) null));
        }

    private AnnouncementContext captureAnnouncementContext() {
        ArgumentCaptor<AnnouncementContext> captor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(captor.capture());
        return captor.getValue();
    }

    @SuppressWarnings("unchecked")
    private <T> T invokePrivateObject(String methodName, Class<?>[] parameterTypes, Object... args) throws Exception {
        Method method = TaskServiceImpl.class.getDeclaredMethod(methodName, parameterTypes);
        method.setAccessible(true);
        return (T) method.invoke(taskService, args);
    }

    private String invokePrivateString(String methodName, Class<?> parameterType, Object argument) throws Exception {
        return (String) invokePrivateObject(methodName, new Class<?>[]{parameterType}, argument);
    }
}