package sdc.taskmanagement.enums;

import sdc.taskmanagement.common.exception.BaseErrorCode;

/**
 * System log domain error codes.
 * @version 1.0
 * @author Thanh
 */
public enum SystemLogErrorCode implements BaseErrorCode {

    SYSTEM_LOG_INVALID_INPUT("SYSTEM_LOG_400_INVALID_INPUT", 400, "Invalid system log input"),
    SYSTEM_LOG_INVALID_DATE_RANGE("SYSTEM_LOG_400_INVALID_DATE_RANGE", 400, "Invalid system log date range");

    private final String code;
    private final int status;
    private final String message;

    SystemLogErrorCode(String code, int status, String message) {
        this.code = code;
        this.status = status;
        this.message = message;
    }

    @Override
    public String getCode() {
        return code;
    }

    @Override
    public int getStatus() {
        return status;
    }

    @Override
    public String getMessage() {
        return message;
    }
}

