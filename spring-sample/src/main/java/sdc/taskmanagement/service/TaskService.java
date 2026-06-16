package sdc.taskmanagement.service;

import org.springframework.stereotype.Service;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.task.*;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentDTO;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentRequest;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelUnassignRequest;

import java.util.List;
import java.util.UUID;

@Service
public interface TaskService {

    /**
     * Searches tasks in a given project based on filtering, sorting, and pagination criteria.
     *
     * @param projectId the unique identifier of the project
     * @param request   the search criteria including filters, sorting, and pagination
     * @return a {@link TaskSearchResponse} containing matched tasks and metadata
     * @throws BusinessException if the project does not exist or access is denied
     */
    TaskSearchResponse search(UUID projectId, TaskSearchRequest request);

    /**
     * Retrieves detailed information of a specific task.
     *
     * @param taskId the unique identifier of the task
     * @return a {@link TaskDetailResponse} containing full task details
     * @throws BusinessException if the task is not found or access is denied
     */
    TaskDetailResponse getDetail(UUID taskId);

    /**
     * Creates a new task under a specific project.
     *
     * @param projectId the unique identifier of the project
     * @param request   the task creation payload
     * @return a {@link TaskResponse} representing the created task
     * @throws BusinessException if the project does not exist or input is invalid
     */
    TaskResponse create(UUID projectId, TaskRequest request);

    /**
     * Updates an existing task.
     * <p>
     * Update rules:
     * <ul>
     *   <li>Fields with {@code null} values are ignored (not updated)</li>
     *   <li>Non-null fields overwrite existing values</li>
     * </ul>
     *
     * @param taskId  the unique identifier of the task
     * @param request the update payload
     * @return a {@link TaskResponse} representing the updated task
     * @throws BusinessException if the task is not found or update is not allowed
     */
    TaskResponse update(UUID taskId, TaskRequest request);

    /**
     * Deletes a task by its ID.
     *
     * @param taskId the unique identifier of the task
     * @throws BusinessException if the task is not found or deletion is not allowed
     */
    void delete(UUID taskId);

    /**
     * Create a new assignment for a specific task.
     *
     * @param taskId the ID of the task to assign
     * @param request the assignment request containing project member information
     * @return the created TaskAssignmentDTO
     */
    TaskAssignmentDTO createAssignment(UUID taskId, TaskAssignmentRequest request);

    /**
     * Update an existing assignment of a specific task.
     *
     * @param taskId the ID of the task whose assignment needs to be updated
     * @param request the assignment request containing updated project member information
     * @return the updated TaskAssignmentDTO
     */
    TaskAssignmentDTO updateAssignment(UUID taskId, TaskAssignmentRequest request);

    /**
     * Delete an assignment from a specific task.
     *
     * @param taskId the ID of the task
     * @param projectMemberId the ID of the project member to be removed from the task
     */
    void deleteAssignment(UUID taskId, UUID projectMemberId);

    /**
     * Assigns a label to a specific task.
     *
     * @param taskId the ID of the task
     * @param request the label assignment request
     * @return the created task-label assignment payload
     */
    TaskLabelAssignmentDTO assignLabel(UUID taskId, TaskLabelAssignmentRequest request);

    /**
     * Unassigns a label from a specific task.
     *
     * @param taskId the ID of the task
     * @param request the label unassignment request
     */
    void unassignLabel(UUID taskId, TaskLabelUnassignRequest request);

    TaskAssignmentResponse getTaskAssignments(UUID taskId);

    List<LabelData> getLabelsByTaskId(UUID taskId);
}
