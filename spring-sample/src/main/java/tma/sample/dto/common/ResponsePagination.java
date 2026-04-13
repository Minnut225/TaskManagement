package tma.sample.dto.common;

/**
 * Pagination model used by response DTOs.
 * @version 1.0
 * @author Thanh
 */
public record ResponsePagination(
        int page,
        int pageSize,
        long total,
        int totalPages,
        boolean hasNext
) {
}
