package sdc.taskmanagement.dto.label;

/**
 * Request DTO for updating an existing label.
 *
 * @version 1.0
 * @author Thanh
 */
public record LabelUpdateRequest(
        String name,
        String colorCode
) {
}
