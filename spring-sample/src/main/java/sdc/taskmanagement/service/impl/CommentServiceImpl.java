package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.comment.CommentDTO;
import sdc.taskmanagement.dto.comment.CommentRequest;
import sdc.taskmanagement.dto.comment.CommentResponse;
import sdc.taskmanagement.entity.Comment;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.Task;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.CommonErrorCode;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.TaskErrorCode;
import sdc.taskmanagement.repository.CommentRepository;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.TaskRepository;
import sdc.taskmanagement.service.CommentService;

import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final TaskRepository taskRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final CommentRepository commentRepository;
    private final SecurityUtil securityUtil;

    @Override
    public CommentResponse createComment(UUID taskId, CommentRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND));

        User currentUser = securityUtil.getCurrentUser();

        ProjectMember currentProjectMember = projectMemberRepository
                .findByUserIdAndProjectId(currentUser.getId(), task.getProject().getId())
                .orElseThrow(() -> new BusinessException(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));

        Comment comment = new Comment();
        comment.setTask(task);
        comment.setContent(request.getContent());
        comment.setCreatedAt(OffsetDateTime.now());
        comment.setProjectMember(currentProjectMember);

        commentRepository.save(comment);

        return CommentResponse.builder()
                .id(comment.getId())
                .taskId(task.getId())
                .content(comment.getContent())
                .build();
    }

    @Override
    public List<CommentDTO> getCommentsByTaskId(UUID taskId) {
        // check task tồn tại
        if (!taskRepository.existsById(taskId)) {
            throw new BusinessException(TaskErrorCode.NOT_FOUND);
        }

        List<Comment> comments = commentRepository.findByTaskIdOrderByCreatedAtDesc(taskId);

        return comments.stream()
                .map(comment -> CommentDTO.builder()
                        .id(comment.getId())
                        .content(comment.getContent())
                        .createdBy(comment.getProjectMember().getUser().getFullName())
                        .createdAt(comment.getCreatedAt())
                        .build())
                .toList();
    }

    @Override
    public CommentResponse updateComment(UUID commentId, CommentRequest request) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new BusinessException(TaskErrorCode.NOT_FOUND_COMMENT));

        User currentUser = securityUtil.getCurrentUser();

        ProjectMember pm = projectMemberRepository
                .findByUserIdAndProjectId(
                        currentUser.getId(),
                        comment.getTask().getProject().getId()
                )
                .orElseThrow(() -> new BusinessException(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND));

        if (!comment.getProjectMember().getId().equals(pm.getId())) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }

        comment.setContent(request.getContent());
        comment.setUpdatedAt(OffsetDateTime.now());

        commentRepository.save(comment);

        return CommentResponse.builder()
                .id(comment.getId())
                .taskId(comment.getTask().getId())
                .content(comment.getContent())
                .build();
    }
}
