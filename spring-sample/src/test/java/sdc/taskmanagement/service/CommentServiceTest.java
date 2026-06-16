package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.comment.CommentDTO;
import sdc.taskmanagement.dto.comment.CommentRequest;
import sdc.taskmanagement.dto.comment.CommentResponse;
import sdc.taskmanagement.entity.*;
import sdc.taskmanagement.repository.CommentRepository;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.TaskRepository;
import sdc.taskmanagement.service.impl.CommentServiceImpl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class CommentServiceImplTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private SecurityUtil securityUtil;

    @InjectMocks
    private CommentServiceImpl commentService;

    @Test
    void createComment_success() {
        // Arrange
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        CommentRequest request = new CommentRequest();
        request.setContent("Test comment");

        Task task = new Task();
        task.setId(taskId);

        Project project = new Project();
        project.setId(projectId);
        task.setProject(project);

        User user = new User();
        user.setId(userId);

        ProjectMember projectMember = new ProjectMember();
        projectMember.setId(UUID.randomUUID());
        projectMember.setUser(user);

        Comment savedComment = new Comment();
        savedComment.setId(UUID.randomUUID());
        savedComment.setTask(task);
        savedComment.setContent(request.getContent());
        savedComment.setProjectMember(projectMember);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(securityUtil.getCurrentUser()).thenReturn(user);
        when(projectMemberRepository.findByUserIdAndProjectId(userId, projectId))
                .thenReturn(Optional.of(projectMember));
        when(commentRepository.save(any(Comment.class)))
                .thenAnswer(invocation -> {
                    Comment c = invocation.getArgument(0);
                    c.setId(UUID.randomUUID()); // giả lập DB generate ID
                    return c;
                });

        // Act
        CommentResponse response = commentService.createComment(taskId, request);

        // Assert
        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals(taskId, response.getTaskId());
        assertEquals(request.getContent(), response.getContent());

        verify(taskRepository).findById(taskId);
        verify(securityUtil).getCurrentUser();
        verify(projectMemberRepository).findByUserIdAndProjectId(userId, projectId);
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    void createComment_taskNotFound() {
        UUID taskId = UUID.randomUUID();
        CommentRequest request = new CommentRequest();

        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> commentService.createComment(taskId, request));

        verify(taskRepository).findById(taskId);
    }

    @Test
    void createComment_projectMemberNotFound() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        CommentRequest request = new CommentRequest();

        Task task = new Task();
        task.setId(taskId);

        Project project = new Project();
        project.setId(projectId);
        task.setProject(project);

        User user = new User();
        user.setId(userId);

        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));
        when(securityUtil.getCurrentUser()).thenReturn(user);
        when(projectMemberRepository.findByUserIdAndProjectId(userId, projectId))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> commentService.createComment(taskId, request));

        verify(projectMemberRepository)
                .findByUserIdAndProjectId(userId, projectId);
    }

    @Test
    void getCommentsByTaskId_success() {
        // Arrange
        UUID taskId = UUID.randomUUID();

        User user = new User();
        user.setFullName("John Doe");

        ProjectMember pm = new ProjectMember();
        pm.setUser(user);

        Comment c1 = new Comment();
        c1.setId(UUID.randomUUID());
        c1.setContent("Comment 1");
        c1.setCreatedAt(OffsetDateTime.now());
        c1.setProjectMember(pm);

        Comment c2 = new Comment();
        c2.setId(UUID.randomUUID());
        c2.setContent("Comment 2");
        c2.setCreatedAt(OffsetDateTime.now().minusDays(1));
        c2.setProjectMember(pm);

        when(taskRepository.existsById(taskId)).thenReturn(true);
        when(commentRepository.findByTaskIdOrderByCreatedAtDesc(taskId))
                .thenReturn(List.of(c1, c2));

        // Act
        List<CommentDTO> result = commentService.getCommentsByTaskId(taskId);

        // Assert
        assertEquals(2, result.size());

        assertEquals(c1.getId(), result.get(0).getId());
        assertEquals("Comment 1", result.get(0).getContent());
        assertEquals("John Doe", result.get(0).getCreatedBy());

        assertEquals(c2.getId(), result.get(1).getId());

        verify(taskRepository).existsById(taskId);
        verify(commentRepository).findByTaskIdOrderByCreatedAtDesc(taskId);
    }
    @Test
    void getCommentsByTaskId_taskNotFound() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.existsById(taskId)).thenReturn(false);

        assertThrows(BusinessException.class,
                () -> commentService.getCommentsByTaskId(taskId));

        verify(taskRepository).existsById(taskId);
        verify(commentRepository, never())
                .findByTaskIdOrderByCreatedAtDesc(any());
    }

    @Test
    void updateComment_success() {
        // Arrange
        UUID commentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        CommentRequest request = new CommentRequest();
        request.setContent("Updated content");

        User user = new User();
        user.setId(userId);

        Project project = new Project();
        project.setId(projectId);

        Task task = new Task();
        task.setId(UUID.randomUUID());
        task.setProject(project);

        ProjectMember pm = new ProjectMember();
        pm.setId(UUID.randomUUID());
        pm.setUser(user);

        Comment comment = new Comment();
        comment.setId(commentId);
        comment.setContent("Old content");
        comment.setTask(task);
        comment.setProjectMember(pm);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(securityUtil.getCurrentUser()).thenReturn(user);
        when(projectMemberRepository.findByUserIdAndProjectId(userId, projectId))
                .thenReturn(Optional.of(pm));
        when(commentRepository.save(any(Comment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CommentResponse response = commentService.updateComment(commentId, request);

        // Assert
        assertNotNull(response);
        assertEquals(commentId, response.getId());
        assertEquals(task.getId(), response.getTaskId());
        assertEquals("Updated content", response.getContent());

        verify(commentRepository).save(comment);
    }

    @Test
    void updateComment_commentNotFound() {
        UUID commentId = UUID.randomUUID();
        CommentRequest request = new CommentRequest();

        when(commentRepository.findById(commentId)).thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> commentService.updateComment(commentId, request));

        verify(commentRepository).findById(commentId);
    }

    @Test
    void updateComment_projectMemberNotFound() {
        UUID commentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

                CommentRequest request = new CommentRequest();

        User user = new User();
        user.setId(userId);

        Project project = new Project();
        project.setId(projectId);

        Task task = new Task();
        task.setProject(project);

        Comment comment = new Comment();
        comment.setId(commentId);
        comment.setTask(task);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(securityUtil.getCurrentUser()).thenReturn(user);
        when(projectMemberRepository.findByUserIdAndProjectId(userId, projectId))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> commentService.updateComment(commentId, request));
    }

    @Test
    void updateComment_forbidden() {
        UUID commentId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

                CommentRequest request = new CommentRequest();

        User user = new User();
        user.setId(userId);

        Project project = new Project();
        project.setId(projectId);

        Task task = new Task();
        task.setProject(project);

        ProjectMember owner = new ProjectMember();
        owner.setId(UUID.randomUUID()); // người tạo comment

        ProjectMember currentPm = new ProjectMember();
        currentPm.setId(UUID.randomUUID()); // user hiện tại (khác owner)

        Comment comment = new Comment();
        comment.setId(commentId);
        comment.setTask(task);
        comment.setProjectMember(owner);

        when(commentRepository.findById(commentId)).thenReturn(Optional.of(comment));
        when(securityUtil.getCurrentUser()).thenReturn(user);
        when(projectMemberRepository.findByUserIdAndProjectId(userId, projectId))
                .thenReturn(Optional.of(currentPm));

        assertThrows(BusinessException.class,
                () -> commentService.updateComment(commentId, request));

        verify(commentRepository, never()).save(any());
    }

}
