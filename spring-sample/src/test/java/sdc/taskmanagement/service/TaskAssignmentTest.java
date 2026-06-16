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
import sdc.taskmanagement.dto.task.TaskAssignmentDTO;
import sdc.taskmanagement.dto.task.TaskAssignmentRequest;
import sdc.taskmanagement.dto.task.TaskAssignmentResponse;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.Task;
import sdc.taskmanagement.entity.TaskAssignment;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.TaskErrorCode;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.TaskAssignmentRepository;
import sdc.taskmanagement.repository.TaskRepository;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.impl.TaskServiceImpl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskAssignmentTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskAssignmentRepository taskAssignmentRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AnnouncementContextHolder announcementContextHolder;

    @Mock
    private NotificationService notificationService;

    @Mock
    private SecurityUtil securityUtil;

    @InjectMocks
    private TaskServiceImpl taskService;

    @Test
    void createAssignment_fail_taskNotFound() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(UUID.randomUUID());

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.createAssignment(taskId, request));

        assertEquals(TaskErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createAssignment_fail_memberNotFound() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Task task = new Task();
        task.setId(taskId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(projectMemberRepository.findById(memberId)).thenReturn(Optional.empty());

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(memberId);

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.createAssignment(taskId, request));

        assertEquals(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createAssignment_fail_duplicate() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Task task = new Task();
        task.setId(taskId);

        ProjectMember pm = new ProjectMember();
        pm.setId(memberId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(projectMemberRepository.findById(memberId)).thenReturn(Optional.of(pm));
        when(taskAssignmentRepository.existsByTaskIdAndProjectMemberId(taskId, memberId)).thenReturn(true);

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(memberId);

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.createAssignment(taskId, request));

        assertEquals(TaskErrorCode.ALREADY_ASSIGNED, ex.getErrorCode());
        verify(taskAssignmentRepository, never()).save(any());
    }

    @Test
    void createAssignment_success() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();

        Project project = new Project();
        project.setName("Test Project");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Task Assignment");
        task.setDescription("Assignment Description");
        task.setDueDate(OffsetDateTime.now().plusDays(1));

        User currentUser = new User();
        currentUser.setId(currentUserId);
        currentUser.setFullName("Requesting User");

        User assigneeUser = new User();
        assigneeUser.setId(UUID.randomUUID());
        assigneeUser.setFullName("Assignee User");
        assigneeUser.setEmail("test@mail.com");

        ProjectMember pm = new ProjectMember();
        pm.setId(memberId);
        pm.setUser(assigneeUser);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(projectMemberRepository.findById(memberId)).thenReturn(Optional.of(pm));
        when(taskAssignmentRepository.existsByTaskIdAndProjectMemberId(taskId, memberId)).thenReturn(false);
        when(taskAssignmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(memberId);

        TaskAssignmentDTO dto = taskService.createAssignment(taskId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertNotNull(dto);
        assertEquals(taskId, dto.getTaskId());
        assertEquals(memberId, dto.getProjectMemberId());
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_ASSIGNED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.actorName()).isEqualTo("Requesting User");
        assertThat(context.projectName()).isEqualTo("Test Project");
        assertThat(context.taskTitle()).isEqualTo("Task Assignment");
        assertThat(context.newData()).containsEntry("projectMemberId", memberId.toString());
        assertThat(context.newData()).containsEntry("assigneeName", "Assignee User");

        verify(taskAssignmentRepository).save(any());
    }

    @Test
    void createAssignment_emailFail_shouldNotThrow() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();

        Project project = new Project();
        project.setName("Test Project");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Task Assignment");
        task.setDescription("Assignment Description");
        task.setDueDate(OffsetDateTime.now().plusDays(1));

        User currentUser = new User();
        currentUser.setId(currentUserId);
        currentUser.setFullName("Requesting User");

        User assigneeUser = new User();
        assigneeUser.setId(UUID.randomUUID());
        assigneeUser.setFullName("Assignee User");
        assigneeUser.setEmail("test@mail.com");

        ProjectMember pm = new ProjectMember();
        pm.setId(memberId);
        pm.setUser(assigneeUser);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(userRepository.findById(currentUserId)).thenReturn(Optional.of(currentUser));
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(projectMemberRepository.findById(memberId)).thenReturn(Optional.of(pm));
        when(taskAssignmentRepository.existsByTaskIdAndProjectMemberId(taskId, memberId)).thenReturn(false);
        when(taskAssignmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        doThrow(new RuntimeException("mail fail")).when(notificationService).sendEmail(any());

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(memberId);

        assertDoesNotThrow(() -> taskService.createAssignment(taskId, request));
        AnnouncementContext context = captureAnnouncementContext();

        assertThat(context.actionType()).isEqualTo(ActionType.TASK_ASSIGNED);
        assertThat(context.actorName()).isEqualTo("Requesting User");
        assertThat(context.projectName()).isEqualTo("Test Project");
        assertThat(context.taskTitle()).isEqualTo("Task Assignment");
    }

    @Test
    void updateAssignment_fail_notFound() {
        UUID taskId = UUID.randomUUID();

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(UUID.randomUUID());

        when(taskAssignmentRepository.findByTaskIdAndProjectMemberId(taskId, request.getProjectMemberId()))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> taskService.updateAssignment(taskId, request));
    }

    @Test
    void updateAssignment_fail_memberNotFound() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        TaskAssignment assignment = new TaskAssignment();
        ProjectMember currentMember = new ProjectMember();
        currentMember.setId(memberId);
        assignment.setProjectMember(currentMember);

        ProjectMember newMember = new ProjectMember();
        newMember.setId(UUID.randomUUID());

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(memberId);
        request.setNewAssignmentId(newMember.getId());

        when(taskAssignmentRepository.findByTaskIdAndProjectMemberId(taskId, memberId)).thenReturn(Optional.of(assignment));
        when(projectMemberRepository.findById(any())).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> taskService.updateAssignment(taskId, request));
    }

    @Test
    void updateAssignment_fail_duplicate() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        TaskAssignment assignment = new TaskAssignment();
        ProjectMember current = new ProjectMember();
        current.setId(UUID.randomUUID());
        assignment.setProjectMember(current);

        ProjectMember newMember = new ProjectMember();
        newMember.setId(UUID.randomUUID());

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(memberId);
        request.setNewAssignmentId(newMember.getId());

        when(taskAssignmentRepository.findByTaskIdAndProjectMemberId(taskId, memberId)).thenReturn(Optional.of(assignment));
        when(projectMemberRepository.findById(newMember.getId())).thenReturn(Optional.of(newMember));
        when(taskAssignmentRepository.existsByTaskIdAndProjectMemberId(taskId, newMember.getId())).thenReturn(true);

        assertThrows(BusinessException.class, () -> taskService.updateAssignment(taskId, request));
    }

    @Test
    void updateAssignment_success() {
        UUID taskId = UUID.randomUUID();
        UUID oldMemberId = UUID.randomUUID();
        UUID newMemberId = UUID.randomUUID();

        Project project = new Project();
        project.setName("Test Project");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);

        ProjectMember old = new ProjectMember();
        old.setId(oldMemberId);

        TaskAssignment assignment = new TaskAssignment();
        assignment.setTask(task);
        assignment.setProjectMember(old);

        ProjectMember newMember = new ProjectMember();
        newMember.setId(newMemberId);

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(oldMemberId);
        request.setNewAssignmentId(newMemberId);

        when(taskAssignmentRepository.findByTaskIdAndProjectMemberId(taskId, oldMemberId)).thenReturn(Optional.of(assignment));
        when(projectMemberRepository.findById(newMemberId)).thenReturn(Optional.of(newMember));
        when(taskAssignmentRepository.existsByTaskIdAndProjectMemberId(taskId, newMemberId)).thenReturn(false);
        when(taskAssignmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        TaskAssignmentDTO result = taskService.updateAssignment(taskId, request);

        assertEquals(taskId, result.getTaskId());
        assertEquals(newMemberId, result.getProjectMemberId());

        verify(taskAssignmentRepository).delete(assignment);
        verify(taskAssignmentRepository).save(argThat(saved -> saved.getProjectMember().getId().equals(newMemberId) && saved.getTask().getId().equals(taskId)));
    }

    @Test
    void updateAssignment_success_sameMember_noChange() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Task task = new Task();
        task.setId(taskId);

        ProjectMember member = new ProjectMember();
        member.setId(memberId);

        TaskAssignment assignment = new TaskAssignment();
        assignment.setTask(task);
        assignment.setProjectMember(member);

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(memberId);
        request.setNewAssignmentId(memberId);

        when(taskAssignmentRepository.findByTaskIdAndProjectMemberId(taskId, memberId)).thenReturn(Optional.of(assignment));
        when(projectMemberRepository.findById(memberId)).thenReturn(Optional.of(member));

        TaskAssignmentDTO result = taskService.updateAssignment(taskId, request);

        assertEquals(taskId, result.getTaskId());
        assertEquals(memberId, result.getProjectMemberId());
        verify(taskAssignmentRepository, never()).delete(any());
        verify(taskAssignmentRepository, never()).save(any());
    }

    @Test
    void getTaskAssignments_fail_taskNotFound() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.existsById(taskId)).thenReturn(false);

        assertThrows(BusinessException.class, () -> taskService.getTaskAssignments(taskId));
    }

    @Test
    void getTaskAssignments_success_emptyList() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.existsById(taskId)).thenReturn(true);
        when(taskAssignmentRepository.findByTaskId(taskId)).thenReturn(List.of());

        TaskAssignmentResponse response = taskService.getTaskAssignments(taskId);

        assertNotNull(response);
        assertEquals(taskId, response.getTaskId());
        assertTrue(response.getProjectMembers().isEmpty());
    }

    @Test
    void getTaskAssignments_success_whenTaskExistsButNoAssignments_shouldReturnEmpty() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.existsById(taskId)).thenReturn(true);
        when(taskAssignmentRepository.findByTaskId(taskId)).thenReturn(List.of());

        TaskAssignmentResponse response = taskService.getTaskAssignments(taskId);

        assertEquals(taskId, response.getTaskId());
        assertTrue(response.getProjectMembers().isEmpty());
    }

    @Test
    void getTaskAssignments_success_withData() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        User user = new User();
        user.setFullName("John Doe");

        ProjectMember pm = new ProjectMember();
        pm.setId(memberId);
        pm.setUser(user);

        TaskAssignment assignment = new TaskAssignment();
        assignment.setProjectMember(pm);

        when(taskRepository.existsById(taskId)).thenReturn(true);
        when(taskAssignmentRepository.findByTaskId(taskId)).thenReturn(List.of(assignment));

        TaskAssignmentResponse response = taskService.getTaskAssignments(taskId);

        assertNotNull(response);
        assertEquals(taskId, response.getTaskId());
        assertEquals(1, response.getProjectMembers().size());

        TaskAssignmentResponse.ProjectMemberDTO dto = response.getProjectMembers().get(0);

        assertEquals(memberId, dto.getProjectMemberId());
        assertEquals("John Doe", dto.getFullname());
    }

    @Test
    void deleteAssignment_fail_notFound() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        when(taskAssignmentRepository.findByTaskIdAndProjectMemberId(taskId, memberId)).thenReturn(Optional.empty());

        BusinessException ex = assertThrows(BusinessException.class, () -> taskService.deleteAssignment(taskId, memberId));

        assertEquals(TaskErrorCode.NOT_FOUND_ASSIGNMENT, ex.getErrorCode());
        verify(taskAssignmentRepository, never()).delete(any());
    }

    @Test
    void deleteAssignment_success() {
        UUID taskId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();

        Project project = new Project();
        project.setName("Task Project");

        User currentUser = new User();
        currentUser.setId(UUID.randomUUID());
        currentUser.setFullName("Unassigning User");

        User assigneeUser = new User();
        assigneeUser.setId(UUID.randomUUID());
        assigneeUser.setFullName("Assignee User");

        ProjectMember projectMember = new ProjectMember();
        projectMember.setId(memberId);
        projectMember.setUser(assigneeUser);

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Unassigned Task");

        TaskAssignment assignment = new TaskAssignment();
        assignment.setTask(task);
        assignment.setProjectMember(projectMember);

        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUser.getId());
        when(userRepository.findById(currentUser.getId())).thenReturn(Optional.of(currentUser));
        when(taskAssignmentRepository.findByTaskIdAndProjectMemberId(taskId, memberId)).thenReturn(Optional.of(assignment));

        assertDoesNotThrow(() -> taskService.deleteAssignment(taskId, memberId));
        AnnouncementContext context = captureAnnouncementContext();

        verify(taskAssignmentRepository).delete(assignment);
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_UNASSIGNED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.actorName()).isEqualTo("Unassigning User");
        assertThat(context.projectName()).isEqualTo("Task Project");
        assertThat(context.taskTitle()).isEqualTo("Unassigned Task");
        assertThat(context.oldData()).containsEntry("projectMemberId", memberId.toString());
        assertThat(context.oldData()).containsEntry("assigneeName", "Assignee User");
        assertThat(context.newData()).isNull();
    }

    private AnnouncementContext captureAnnouncementContext() {
        ArgumentCaptor<AnnouncementContext> captor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(captor.capture());
        return captor.getValue();
    }
}