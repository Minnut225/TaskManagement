package tma.sample.dto.user;

import lombok.Data;

@Data
public class UserSearchRequest {

    private String keyword;

    private Filters filters;
    private Pagination pagination;
    private Sort sort;

    @Data
    public static class Filters {
        private String email;
        private String username;
        private String role;
        private Boolean isActive;
    }

    @Data
    public static class Pagination {
        private int page = 0;
        private int pageSize = 10;
    }

    @Data
    public static class Sort {
        private String sortBy = "id";
        private String sortOrder = "asc"; // asc | desc
    }
}
