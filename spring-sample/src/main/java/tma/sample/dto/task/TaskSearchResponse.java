package tma.sample.dto.task;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import lombok.Builder;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class TaskSearchResponse {

    private List<TaskItem> items;
    private Pagination pagination;

    @Data
    @Builder
    public static class TaskItem {
        private UUID id;
        private String title;
        private String description;
        private OffsetDateTime startDate;
        private OffsetDateTime dueDate;
    }

    @Data
    @Builder
    public static class Pagination {
        private int page;
        private int pageSize;
        private long total;
        private int totalPages;
        private boolean hasNext;
    }
}
