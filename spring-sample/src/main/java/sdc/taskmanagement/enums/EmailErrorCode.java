package sdc.taskmanagement.enums;

import sdc.taskmanagement.common.exception.BaseErrorCode;

/**
 * Email domain error codes.
 * @version 1.0
 * @author Thanh
 */
public enum EmailErrorCode implements BaseErrorCode {

    EMAIL_NOT_FOUND("EMAIL_404_NOT_FOUND", 404, "Email log not found"),
    EMAIL_PROJECT_NOT_FOUND("EMAIL_404_PROJECT_NOT_FOUND", 404, "Project not found"),
    EMAIL_INVALID_INPUT("EMAIL_400_INVALID_INPUT", 400, "Invalid email input"),
    EMAIL_INVALID_DATE_RANGE("EMAIL_400_INVALID_DATE_RANGE", 400, "Invalid email date range"),
    EMAIL_TEMPLATE_NOT_CONFIGURED("EMAIL_500_TEMPLATE_NOT_CONFIGURED", 500, "Email template is not configured"),
    EMAIL_SEND_FAILED("EMAIL_500_SEND_FAILED", 500, "Failed to send email");

    private final String code;
    private final int status;
    private final String message;

    EmailErrorCode(String code, int status, String message) {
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

