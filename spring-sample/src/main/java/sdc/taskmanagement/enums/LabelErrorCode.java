package sdc.taskmanagement.enums;

import sdc.taskmanagement.common.exception.BaseErrorCode;

/**
 * Error codes for label module.
 * @version 1.0
 * @author Thanh
 */
public enum LabelErrorCode implements BaseErrorCode {

    LABEL_NOT_FOUND("LABEL_404_NOT_FOUND", 404, "Label not found"),
    LABEL_DUPLICATE_NAME("LABEL_409_DUPLICATE_NAME", 409, "Label name already exists in project"),
    LABEL_INVALID_INPUT("LABEL_400_INVALID_INPUT", 400, "Invalid label input"),
    LABEL_ACCESS_DENIED("LABEL_403_ACCESS_DENIED", 403, "Access denied to label"),
    LABEL_PROJECT_NOT_FOUND("LABEL_404_PROJECT_NOT_FOUND", 404, "Project not found");

    private final String code;
    private final int status;
    private final String message;

    LabelErrorCode(String code, int status, String message) {
        this.code = code;
        this.status = status;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public int getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }
}

