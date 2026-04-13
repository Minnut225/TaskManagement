package tma.sample.dto.label;

/**
 * Response DTO for label data.
 *
 * @version 1.0
 * @author Thanh
 */
public record LabelData(
        String id,
        String name,
        String colorCode,
        String createdAt
) {
}
