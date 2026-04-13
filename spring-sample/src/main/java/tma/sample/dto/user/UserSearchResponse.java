package tma.sample.dto.user;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@Builder
public class UserSearchResponse {

    private List<UserItem> items;
    private Pagination pagination;

    @Data
    @Builder
    public static class UserItem {
        private UUID id;
        private String username;
        private String email;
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
