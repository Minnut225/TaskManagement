package sdc.taskmanagement.common.response.metadata;

/**
 * Shared sort model for request DTOs.
 * @version 1.0
 * @author Thanh
 */
public record Sort(
    String sortBy,
    String sortOrder
) {
}
