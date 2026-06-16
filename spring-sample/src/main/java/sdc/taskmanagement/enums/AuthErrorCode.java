package sdc.taskmanagement.enums;

import sdc.taskmanagement.common.exception.BaseErrorCode;

public enum AuthErrorCode implements BaseErrorCode {

    AUTH_UNAUTHORIZED("AUTH_401_UNAUTHORIZED", 401, "Unauthorized"),
    AUTH_INVALID_TOKEN("AUTH_401_INVALID_TOKEN", 401, "Invalid token"),
    AUTH_TOKEN_EXPIRED("AUTH_401_TOKEN_EXPIRED", 401, "Token expired"),
    AUTH_USER_NOT_FOUND("AUTH_404_USER_NOT_FOUND", 404, "User not found"),
    AUTH_LOGIN_FAILED("AUTH_400_LOGIN_FAILED", 400, "Login failed"),
    AUTH_INVALID_CREDENTIALS("AUTH_400_INVALID_CREDENTIALS", 400, "Invalid credentials"),
    AUTH_FORBIDDEN("AUTH_403_FORBIDDEN", 403, "Access denied");

    private final String code;
    private final int status;
    private final String message;

    AuthErrorCode(String code, int status, String message) {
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
