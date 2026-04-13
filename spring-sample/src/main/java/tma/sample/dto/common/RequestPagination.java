package tma.sample.dto.common;

/**
 * Pagination model used by request DTOs.
 * @version 1.0
 * @author Thanh
 */
public record RequestPagination(
        Integer page,
        Integer pageSize
) {
}
