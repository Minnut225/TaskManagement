package sdc.taskmanagement.service;

import org.springframework.stereotype.Service;

import sdc.taskmanagement.dto.comment.CommentDTO;
import sdc.taskmanagement.dto.comment.CommentRequest;
import sdc.taskmanagement.dto.comment.CommentResponse;

import java.util.List;
import java.util.UUID;


@Service
public interface CommentService {

    /**
     * Create a new comment for a specific task.
     *
     * @param taskId the ID of the task
     * @param request the comment request containing content
     * @return the created CommentResponse
     */
    CommentResponse createComment(UUID taskId, CommentRequest request);

    /**
     * Get all comments of a specific task.
     *
     * @param taskId the ID of the task
     * @return list of CommentDTO
     */
    List<CommentDTO> getCommentsByTaskId(UUID taskId);

    /**
     * Update a comment by its ID.
     *
     * @param commentId the ID of the comment
     * @param request the request containing updated content
     * @return the updated CommentResponse
     */
    CommentResponse updateComment(UUID commentId, CommentRequest request);
}
