package tma.sample.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tma.sample.common.constant.ApiPaths;
import tma.sample.common.response.ApiResponse;
import tma.sample.common.response.ResponseBuilder;
import tma.sample.dto.task.*;
import tma.sample.service.task.TaskService;

import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.TASKS)
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    @PostMapping(ApiPaths.SEARCH)
    public ResponseEntity<ApiResponse<TaskSearchResponse>> search(@RequestBody TaskSearchRequest request) {

        TaskSearchResponse response = taskService.search(request);
        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get tasks success")
        );
    }

    @PostMapping()
    public ResponseEntity<ApiResponse<TaskResponse>> create(@RequestBody TaskRequest request) {

        TaskResponse response = taskService.create(request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Create task success")
        );
    }

    @PutMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskResponse>> update(
            @PathVariable("taskId") UUID taskId,
            @RequestBody TaskRequest request
    ) {

        TaskResponse response = taskService.update(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Update task success")
        );
    }

    @DeleteMapping("/{taskId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable("taskId") UUID taskId
    ) {

        taskService.delete(taskId);

        return ResponseEntity.ok(
                ResponseBuilder.success(null, "Delete task success")
        );
    }

    @PostMapping(ApiPaths.TASK_ASSIGNMENT)
    public ResponseEntity<ApiResponse<TaskAssignmentDTO>> createAssignment(
            @PathVariable UUID taskId,
            @RequestBody @Valid TaskAssignmentRequest request
    ) {

        TaskAssignmentDTO response = taskService.createAssignment(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Assign member to task success")
        );
    }

    @PutMapping(ApiPaths.TASK_ASSIGNMENT)
    public ResponseEntity<ApiResponse<TaskAssignmentDTO>> updateAssignment(
            @PathVariable UUID taskId,
            @RequestBody @Valid TaskAssignmentRequest request
    ) {

        TaskAssignmentDTO response = taskService.updateAssignment(taskId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Assign member to task success")
        );
    }

    @DeleteMapping(ApiPaths.TASK_ASSIGNMENT)
    public ResponseEntity<ApiResponse<Void>> deleteAssignment(
            @PathVariable UUID taskId,
            @PathVariable UUID assignmentId
    ) {

        taskService.deleteAssignment(taskId, assignmentId);

        return ResponseEntity.ok(
                ResponseBuilder.success(null, "Unassign member success")
        );
    }
}
