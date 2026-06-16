package sdc.taskmanagement.dto.label;

/**
 * Request DTO for creating a new label.
 *
 * @version 1.0
 * @author Thanh
 */
public record LabelCreateRequest(
        String name,
        String colorCode
) {
}
