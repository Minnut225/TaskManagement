package tma.sample.service.task;

import jakarta.validation.Valid;
import org.springframework.stereotype.Service;
import tma.sample.dto.task.*;

import java.util.UUID;

@Service
public interface TaskService {

    TaskSearchResponse search(TaskSearchRequest request);

    TaskResponse create(TaskRequest request);

    TaskResponse update(UUID taskId, TaskRequest request);

    void delete(UUID taskId);

    TaskAssignmentDTO createAssignment(UUID taskId, TaskAssignmentRequest request);

    TaskAssignmentDTO updateAssignment(UUID taskId, TaskAssignmentRequest request);

    void deleteAssignment(UUID taskId, UUID assignmentId);
}
