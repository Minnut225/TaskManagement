package sdc.taskmanagement.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSearchResponse {

    private List<UserItem> items;
    private Pagination pagination;

    @Getter
    @Setter
    @Builder
    public static class UserItem {
        private UUID id;
        private String username;
        private String email;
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
