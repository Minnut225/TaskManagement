package tma.sample.service.task.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import tma.sample.dto.task.*;
import tma.sample.entity.Task;
import tma.sample.repository.TaskRepository;
import tma.sample.service.task.TaskService;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskServiceImplement implements TaskService {

    private final TaskRepository taskRepository;

    @Override
    public TaskSearchResponse search(TaskSearchRequest request) {
        return null;
    }

    @Override
    public TaskResponse create(TaskRequest request){
        return null;
    }

    @Override
    public TaskResponse update(UUID taskId, TaskRequest request) {
        return null;
    }

    @Override
    public void delete(UUID taskId) {

    }

    @Override
    public TaskAssignmentDTO createAssignment(UUID taskId, TaskAssignmentRequest request) {
        return null;
    }

    @Override
    public TaskAssignmentDTO updateAssignment(UUID taskId, TaskAssignmentRequest request) {
        return null;
    }

    @Override
    public void deleteAssignment(UUID taskId, UUID assignmentId) {

    }

}
//    @Override
//    public TaskSearchResponse search(TaskSearchRequest request) {
//
//        Sort sort = Sort.by(
//                request.getSort().getSortOrder().equalsIgnoreCase("desc")
//                        ? Sort.Direction.DESC
//                        : Sort.Direction.ASC,
//                request.getSort().getSortBy()
//        );
//
//        Pageable pageable = PageRequest.of(
//                request.getPagination().getPage() - 1, // nếu FE gửi từ 1 thì nhớ -1
//                request.getPagination().getPageSize(),
//                sort
//        );
//
//        Page<Task> page = taskRepository.search(
//                request.getFilters().getTitle(),
//                request.getFilters().getStatus(),
//                request.getFilters().getLabel(),
//                request.getFilters().getAssignee(),
//                pageable
//        );
//
//        // map items
//        List<TaskSearchResponse.TaskItem> items = page.getContent()
//                .stream()
//                .map(t -> TaskSearchResponse.TaskItem.builder()
//                        .id(t.getId())
//                        .title(t.getTitle())
//                        .description(t.getDescription())
//                        .startDate(t.getStartDate())
//                        .dueDate(t.getDueDate())
//                        .build())
//                .toList();
//
//        return TaskSearchResponse.builder()
//                .items(items)
//                .pagination(TaskSearchResponse.Pagination.builder()
//                        .page(page.getNumber())
//                        .pageSize(page.getSize())
//                        .total(page.getTotalElements())
//                        .totalPages(page.getTotalPages())
//                        .hasNext(page.hasNext())
//                        .build())
//                .build();
//    }

