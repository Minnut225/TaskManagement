package sdc.taskmanagement.enums;

import sdc.taskmanagement.common.exception.BaseErrorCode;

public enum TaskErrorCode implements BaseErrorCode {

    NOT_FOUND("TASK_404_NOT_FOUND", 404, "Task not found"),
    NOT_FOUND_ASSIGNMENT("TASK_404_ASSIGNMENT_NOT_FOUND", 404, "Task assignment not found"),
    NOT_FOUND_LABEL("TASK_404_LABEL_NOT_FOUND", 404, "Task label not found"),
    PARENT_TASK_NOT_FOUND("TASK_404_PARENT_TASK_NOT_FOUND", 404, "Parent task not found"),
    NOT_FOUND_COMMENT("TASK_404_COMMENT_NOT_FOUND", 404, "Comment not found"),
    INVALID_INPUT("TASK_400_INVALID_INPUT", 400, "Invalid task input"),
    DUPLICATE_TITLE("TASK_409_DUPLICATE_TITLE", 409, "Task title already exists"),
    LABEL_PROJECT_MISMATCH("TASK_400_LABEL_PROJECT_MISMATCH", 400, "Label does not belong to task project"),
    INVALID_STATUS("TASK_400_INVALID_STATUS", 400, "Invalid task status"),
    INVALID_CONTENT("TASK_400_INVALID_CONTENT", 400, "Invalid content"),
    INVALID_DATE_RANGE("TASK_400_INVALID_DATE_RANGE", 400, "Invalid date range"),
    INVALID_PARENT("TASK_400_INVALID_PARENT", 400, "Invalid parent task"),
    TASK_PROJECT_MISMATCH("TASK_400_TASK_PROJECT_MISMATCH", 400, "Parent task must belong to the same project"),
    FORBIDDEN("TASK_403_FORBIDDEN", 403, "No permission"),
    ALREADY_ASSIGNED("TASK_409_ALREADY_ASSIGNED", 409, "Task already assigned"),
    LABEL_ALREADY_ASSIGNED("TASK_409_LABEL_ALREADY_ASSIGNED", 409, "Label already assigned to task"),
    LABEL_NOT_ASSIGNED("TASK_404_LABEL_NOT_ASSIGNED", 404, "Label is not assigned to task"),
    ALREADY_COMPLETED("TASK_409_ALREADY_COMPLETED", 409, "Task already completed");

    private final String code;
    private final int status;
    private final String message;

    TaskErrorCode(String code, int status, String message) {
        this.code = code;
        this.status = status;
        this.message = message;
    }

    public String getCode() { return code; }
    public int getStatus() { return status; }
    public String getMessage() { return message; }
}
