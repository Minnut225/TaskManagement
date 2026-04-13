package tma.sample.dto.task;

import lombok.Data;

@Data
public class TaskSearchRequest {

    private Filters filters;
    private Pagination pagination;
    private Sort sort;

    @Data
    public static class Filters {
        private String title;
        private String status;
        private String label;
        private String assignee;
    }

    @Data
    public static class Pagination {
        private int page = 0;
        private int pageSize = 10;
    }

    @Data
    public static class Sort {
        private String sortBy = "createdAt"; // default
        private String sortOrder = "desc";   // asc | desc
    }
}
