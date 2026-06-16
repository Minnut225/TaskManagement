package sdc.taskmanagement.dto.user;

import lombok.Setter;
import lombok.Getter;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.enums.UserStatus;

@Getter
@Setter
public class UserSearchRequest {

    private String keyword;

    private Filters filters;
    private Pagination pagination;
    private Sort sort;

    @Getter
    @Setter
    public static class Filters {
        private String email;
        private String username;
        private UserRole role;
        private UserStatus isActive;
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
        private String sortBy = "id";
        private String sortOrder = "asc"; // asc | desc
    }
}
