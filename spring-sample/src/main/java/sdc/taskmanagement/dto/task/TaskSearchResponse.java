package sdc.taskmanagement.dto.task;

import lombok.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import sdc.taskmanagement.enums.TaskStatus;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class TaskSearchResponse {

    private List<TaskItem> items;
    private Pagination pagination;

    @Getter
    @Setter
    @Builder
    public static class TaskItem {
        private UUID id;
        private String title;
        private String description;
        private TaskStatus status;
        private OffsetDateTime startDate;
        private OffsetDateTime dueDate;
    }

    @Getter
    @Setter
    @Builder
    public static class Pagination {
        private int page;
        private int pageSize;
        private long total;
        private int totalPages;
        private boolean hasNext;
    }
}
