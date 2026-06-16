package sdc.taskmanagement.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.aop.AnnouncementContextHolder;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentRequest;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelUnassignRequest;
import sdc.taskmanagement.entity.Label;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.Task;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.repository.LabelRepository;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.ProjectRepository;
import sdc.taskmanagement.repository.TaskAssignmentRepository;
import sdc.taskmanagement.repository.TaskLabelRepository;
import sdc.taskmanagement.repository.TaskRepository;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.impl.TaskServiceImpl;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LabelAssignAnnouncementTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private TaskAssignmentRepository taskAssignmentRepository;
    @Mock
    private TaskLabelRepository taskLabelRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private LabelRepository labelRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AnnouncementContextHolder announcementContextHolder;
    @Mock
    private NotificationService notificationService;
    @Mock
    private SecurityUtil securityUtil;

    private TaskServiceImpl taskService;

    @BeforeEach
    void setUp() {
        taskService = new TaskServiceImpl(
                taskRepository,
                taskAssignmentRepository,
                taskLabelRepository,
                projectRepository,
                projectMemberRepository,
                labelRepository,
                userRepository,
                announcementContextHolder,
                notificationService,
                securityUtil
        );
    }

    @Test
    void assignLabel_shouldPrepareAnnouncementContext() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("TM Core");

        Task task = new Task();
        task.setId(taskId);
        task.setTitle("Implement API");
        task.setProject(project);

        Label label = new Label();
        label.setId(labelId);
        label.setName("Backend");
        label.setProject(project);

        User actor = new User();
        actor.setId(actorId);
        actor.setFullName("Thanh Nguyen");

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(taskLabelRepository.existsByTask_IdAndLabel_Id(taskId, labelId)).thenReturn(false);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));

        taskService.assignLabel(taskId, new TaskLabelAssignmentRequest(labelId));

        ArgumentCaptor<AnnouncementContext> captor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(captor.capture());
        AnnouncementContext context = captor.getValue();

        assertThat(context.actionType()).isEqualTo(ActionType.TASK_LABEL_ASSIGNED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.entityId()).isEqualTo(taskId);
        assertThat(context.actorId()).isEqualTo(actorId);
        assertThat(context.actorName()).isEqualTo("Thanh Nguyen");
        assertThat(context.projectName()).isEqualTo("TM Core");
        assertThat(context.taskTitle()).isEqualTo("Implement API");
        assertThat(context.labelName()).isEqualTo("Backend");
        assertThat(context.oldData()).isNull();
        assertThat(context.newData()).containsEntry("labelId", labelId.toString());
        assertThat(context.description()).contains("assigned label 'Backend'").contains("Implement API").contains("TM Core");
    }

    @Test
    void unassignLabel_shouldPrepareAnnouncementContext() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("TM Core");

        Task task = new Task();
        task.setId(taskId);
        task.setTitle("Implement API");
        task.setProject(project);

        Label label = new Label();
        label.setId(labelId);
        label.setName("Backend");
        label.setProject(project);

        User actor = new User();
        actor.setId(actorId);
        actor.setFullName("Thanh Nguyen");

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(taskLabelRepository.existsByTask_IdAndLabel_Id(taskId, labelId)).thenReturn(true);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(actorId);
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));
        doNothing().when(taskLabelRepository).deleteByTask_IdAndLabel_Id(taskId, labelId);

        taskService.unassignLabel(taskId, new TaskLabelUnassignRequest(labelId));

        ArgumentCaptor<AnnouncementContext> captor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(captor.capture());
        AnnouncementContext context = captor.getValue();

        assertThat(context.actionType()).isEqualTo(ActionType.TASK_LABEL_UNASSIGNED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.entityId()).isEqualTo(taskId);
        assertThat(context.actorId()).isEqualTo(actorId);
        assertThat(context.oldData()).containsEntry("labelId", labelId.toString());
        assertThat(context.newData()).isNull();
        assertThat(context.description()).contains("removed label 'Backend'").contains("Implement API").contains("TM Core");
    }
}