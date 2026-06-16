package sdc.taskmanagement.enums;

import sdc.taskmanagement.common.exception.BaseErrorCode;

public enum UserErrorCode implements BaseErrorCode {

    NOT_FOUND("USER_404_NOT_FOUND", 404, "User not found"),
    INVALID_INPUT("USER_400_INVALID_INPUT", 400, "Invalid user input"),
    INVALID_PASSWORD("USER_400_INVALID_PASSWORD", 400, "Invalid old password"),
    PASSWORD_DUPLICATE("USER_400_PASSWORD_DUPLICATE", 400,
            "New password must be different from old password"),
    EMAIL_EXISTS("USER_409_EMAIL_ALREADY_EXISTS", 409, "Email already exists"),
    USERNAME_EXISTS("USER_409_USERNAME_ALREADY_EXISTS", 409, "Username already exists"),
    FORBIDDEN("USER_403_FORBIDDEN", 403, "No permission");

    private final String code;
    private final int status;
    private final String message;

    UserErrorCode(String code, int status, String message) {
        this.code = code;
        this.status = status;
        this.message = message;
    }

    public String getCode() { return code; }
    public int getStatus() { return status; }
    public String getMessage() { return message; }
}
