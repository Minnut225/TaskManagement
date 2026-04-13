package tma.sample.common.exception.task;

import tma.sample.common.exception.BaseErrorCode;

public enum TaskErrorCode implements BaseErrorCode {

    NOT_FOUND("TASK_404_NOT_FOUND", 404, "Task not found"),
    INVALID_INPUT("TASK_400_INVALID_INPUT", 400, "Invalid task input"),
    DUPLICATE_TITLE("TASK_409_DUPLICATE_TITLE", 409, "Task title already exists"),
    INVALID_STATUS("TASK_400_INVALID_STATUS", 400, "Invalid task status"),
    INVALID_DATE_RANGE("TASK_400_INVALID_DATE_RANGE", 400, "Invalid date range"),
    FORBIDDEN("TASK_403_FORBIDDEN", 403, "No permission"),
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
