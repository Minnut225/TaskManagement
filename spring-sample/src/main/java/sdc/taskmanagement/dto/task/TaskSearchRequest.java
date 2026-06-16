package sdc.taskmanagement.dto.task;

import lombok.Setter;
import lombok.Getter;

@Getter
@Setter
public class TaskSearchRequest {

    private Filters filters;
    private Pagination pagination;
    private Sort sort;

    @Getter
    @Setter
    public static class Filters {
        private String title;
        private String status;
        private String label;
        private String assigneeName;
    }

    @Getter
    @Setter
    public static class Pagination {
        private int page = 1;
        private int pageSize = 10;
    }

    @Getter
    @Setter
    public static class Sort {
        private String sortBy = "createdAt"; // default
        private String sortOrder = "desc"; // asc | desc
    }
}
