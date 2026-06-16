package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.common.swagger.GetApiResponses;
import sdc.taskmanagement.common.swagger.PatchApiResponses;
import sdc.taskmanagement.dto.comment.CommentDTO;
import sdc.taskmanagement.dto.comment.CommentRequest;
import sdc.taskmanagement.dto.comment.CommentResponse;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.task.*;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentDTO;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentRequest;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelUnassignRequest;
import sdc.taskmanagement.service.CommentService;
import sdc.taskmanagement.service.TaskService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.TASKS)
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "Task management APIs")
public class TaskController {

    private final TaskService taskService;
    private final CommentService commentService;

    @Operation(summary = "Get task detail", description = "Retrieve detail of a task by ID")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get task detail success")
    @PatchApiResponses
    @GetMapping(ApiPaths.TASK_BY_ID)
    public ResponseEntity<ApiResponse<TaskDetailResponse>> getDetail(
            @PathVariable("taskId") UUID taskId
    ) {

        TaskDetailResponse response = taskService.getDetail(taskId);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get task detail success")
        );
    }

    @Operation(
            summary = "Update task",
            description = "Update an existing task by taskId"
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "200",
            description = "Update task success"
    )
    @PatchApiResponses
    @PutMapping(ApiPaths.TASK_BY_ID)
    public ResponseEntity<ApiResponse<TaskResponse>> update(
            @PathVariable("taskId") UUID taskId,
            @SchemaValidated(schemaPath = "schemas/task/task-request.schema.json", objectName = "taskRequest")
            @RequestBody TaskRequest request
    ) {

        TaskResponse response = taskService.update(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Update task success")
        );
    }

    @Operation(summary = "Delete task", description = "Delete a task by ID")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Delete task success")
    @PatchApiResponses
    @DeleteMapping(ApiPaths.TASK_BY_ID)
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable("taskId") UUID taskId
    ) {

        taskService.delete(taskId);

        return ResponseEntity.ok(
                ResponseBuilder.success(null, "Delete task success")
        );
    }

    @Operation(
            summary = "Get task assignments",
            description = "Get all members assigned to a task"
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "200",
            description = "Get task assignments success"
    )
    @GetApiResponses
    @GetMapping(ApiPaths.TASK_ASSIGNMENT)
    public ResponseEntity<ApiResponse<TaskAssignmentResponse>> getTaskAssignments(
            @PathVariable UUID taskId
    ) {

        TaskAssignmentResponse response = taskService.getTaskAssignments(taskId);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get task assignments success")
        );
    }

    @Operation(summary = "Assign member to task", description = "Create assignment for a task")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Assign member to task success")
    @PatchApiResponses
    @PostMapping(ApiPaths.TASK_ASSIGNMENT)
    public ResponseEntity<ApiResponse<TaskAssignmentDTO>> createAssignment(
            @PathVariable UUID taskId,
            @SchemaValidated(schemaPath = "schemas/task-assignment/task-assignment-create-request.schema.json", objectName = "taskAssignmentRequest")
            @RequestBody TaskAssignmentRequest request
    ) {

        TaskAssignmentDTO response = taskService.createAssignment(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Assign member to task success")
        );
    }

    @Operation(summary = "Update task assignment", description = "Update assignment of a task")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Update assignment success")
    @PatchApiResponses
    @PutMapping(ApiPaths.TASK_ASSIGNMENT)
    public ResponseEntity<ApiResponse<TaskAssignmentDTO>> updateAssignment(
            @PathVariable("taskId") UUID taskId,
            @SchemaValidated(schemaPath = "schemas/task-assignment/task-assignment-update-request.schema.json", objectName = "taskAssignmentRequest")
            @RequestBody TaskAssignmentRequest request
    ) {

        TaskAssignmentDTO response = taskService.updateAssignment(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Update assignment success")
        );
    }

    @Operation(summary = "Unassign member", description = "Remove a member from task")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Unassign member success")
    @PatchApiResponses
    @DeleteMapping(ApiPaths.ASSIGNMENT)
    public ResponseEntity<ApiResponse<Void>> deleteAssignment(
            @SchemaValidated(schemaPath = "schemas/task-assignment/task-assignment-delete-request.schema.json", objectName = "deleteTaskAssignmentRequest")
            @RequestBody DeleteTaskAssignmentRequest request
    ) {

        taskService.deleteAssignment(request.getTaskId(), request.getProjectMemberId());

        return ResponseEntity.ok(
                ResponseBuilder.success(null, "Unassign member success")
        );
    }

    /**
     * <PRE>
     * 1.Function name:
     *    assignLabel
     *
     * 2.The outline:
     *         Assigns a label to a task.
     *
     * 3.Function explanation:
     *         Calls the task service to assign the label and returns the response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param taskId the ID of the task to assign the label to
     * @param request the request containing label assignment details
     * @return ResponseEntity with the assignment DTO
     */
    @Operation(summary = "Assign label", description = "Assign a label to a task")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Assign label success")
    @PatchApiResponses
    @PostMapping(ApiPaths.TASK_LABELS)
    public ResponseEntity<ApiResponse<TaskLabelAssignmentDTO>> assignLabel(
            @PathVariable UUID taskId,
            @SchemaValidated(schemaPath = "schemas/task-label/task-label-assign-request.schema.json", objectName = "taskLabelAssignmentRequest")
            @RequestBody TaskLabelAssignmentRequest request
    ) {

        TaskLabelAssignmentDTO response = taskService.assignLabel(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Assign label to task success")
        );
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
     *         Calls the task service to unassign the label.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param taskId the ID of the task to unassign the label from
     * @param request the request containing label unassignment details
     * @return ResponseEntity with success message
     */
    @Operation(summary = "Unassign label", description = "Remove a label from a task")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Unassign label success")
    @PatchApiResponses
    @DeleteMapping(ApiPaths.TASK_LABELS)
    public ResponseEntity<ApiResponse<Void>> unassignLabel(
            @PathVariable UUID taskId,
            @SchemaValidated(schemaPath = "schemas/task-label/task-label-unassign-request.schema.json", objectName = "taskLabelUnassignRequest")
            @RequestBody TaskLabelUnassignRequest request
    ) {

        taskService.unassignLabel(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(null, "Unassign label from task success")
        );
    }

    @Operation(summary = "Create comment", description = "Create a new comment for a task")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Create comment success")
    @PatchApiResponses
    @PostMapping(ApiPaths.TASK_COMMENT)
    public ResponseEntity<ApiResponse<CommentResponse>> createComment(
            @PathVariable UUID taskId,
            @SchemaValidated(schemaPath = "schemas/comment/comment-create-request.schema.json", objectName = "commentRequest")
            @RequestBody CommentRequest request
    ) {
        CommentResponse response = commentService.createComment(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Create comment success")
        );
    }

    @Operation(summary = "Get comments", description = "Retrieve all comments of a task")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get comments success")
    @PatchApiResponses
    @GetMapping(ApiPaths.TASK_COMMENT)
    public ResponseEntity<ApiResponse<List<CommentDTO>>> getCommentsByTaskId(
            @PathVariable UUID taskId
    ) {
        List<CommentDTO> response = commentService.getCommentsByTaskId(taskId);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get comments success")
        );
    }

    @Operation(summary = "Get labels", description = "Retrieve all labels of a task")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get labels success")
    @PatchApiResponses
    @GetMapping(ApiPaths.TASK_LABELS)
    public ResponseEntity<ApiResponse<List<LabelData>>> getLabelsByTaskId(
            @PathVariable UUID taskId
    ) {

        List<LabelData> response = taskService.getLabelsByTaskId(taskId);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get labels success")
        );
    }
}
