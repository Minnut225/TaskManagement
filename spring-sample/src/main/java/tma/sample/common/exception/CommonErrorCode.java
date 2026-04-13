package tma.sample.common.exception;

public enum CommonErrorCode implements BaseErrorCode {

    INTERNAL_ERROR("COMMON_500_INTERNAL_ERROR", 500, "Internal server error"),
    BAD_REQUEST("COMMON_400_BAD_REQUEST", 400, "Bad request"),
    FILE_EMPTY("COMMON_400_FILE_EMPTY", 400, "File is empty"),
    INVALID_FILE_TYPE("COMMON_400_INVALID_FILE", 400, "Invalid file type"),
    INVALID_CSV_FORMAT("COMMON_400_INVALID_CSV", 400, "Invalid CSV format"),
    INVALID_DATA("COMMON_400_INVALID_DATA", 400, "Invalid data"),
    VALIDATION_ERROR("COMMON_422_VALIDATION_ERROR", 422, "Validation error"),
    NOT_FOUND("COMMON_404_NOT_FOUND", 404, "Resource not found"),
    FORBIDDEN("COMMON_403_FORBIDDEN", 403, "Forbidden"),
    UNAUTHORIZED("COMMON_401_UNAUTHORIZED", 401, "Unauthorized"),
    CONFLICT("COMMON_409_CONFLICT", 409, "Conflict");

    private final String code;
    private final int status;
    private final String message;

    CommonErrorCode(String code, int status, String message) {
        this.code = code;
        this.status = status;
        this.message = message;
    }

    public String getCode() { return code; }
    public int getStatus() { return status; }
    public String getMessage() { return message; }
}
