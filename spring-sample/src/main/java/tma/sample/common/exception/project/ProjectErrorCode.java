package tma.sample.common.exception.prooject;

import tma.sample.common.exception.BaseErrorCode;

public enum ProjectErrorCode implements BaseErrorCode {

    // ===== NOT FOUND =====
    PROJECT_NOT_FOUND("PROJECT_404_NOT_FOUND", 404, "Project not found"),

    // ===== VALIDATION =====
    PROJECT_INVALID_INPUT("PROJECT_400_INVALID_INPUT", 400, "Invalid project input"),
    PROJECT_NAME_REQUIRED("PROJECT_400_NAME_REQUIRED", 400, "Project name is required"),
    PROJECT_NAME_TOO_LONG("PROJECT_400_NAME_TOO_LONG", 400, "Project name is too long"),
    PROJECT_DESCRIPTION_TOO_LONG("PROJECT_400_DESCRIPTION_TOO_LONG", 400, "Project description is too long"),

    // ===== BUSINESS LOGIC =====
    PROJECT_ALREADY_EXISTS("PROJECT_409_ALREADY_EXISTS", 409, "Project already exists"),
    PROJECT_DUPLICATE_NAME("PROJECT_409_DUPLICATE_NAME", 409, "Project name already exists"),

    PROJECT_ALREADY_ARCHIVED("PROJECT_409_ALREADY_ARCHIVED", 409, "Project already archived"),
    PROJECT_NOT_ARCHIVED("PROJECT_400_NOT_ARCHIVED", 400, "Project is not archived"),

    PROJECT_ALREADY_DELETED("PROJECT_409_ALREADY_DELETED", 409, "Project already deleted"),

    // ===== PERMISSION =====
    PROJECT_FORBIDDEN("PROJECT_403_FORBIDDEN", 403, "No permission for project"),
    PROJECT_ACCESS_DENIED("PROJECT_403_ACCESS_DENIED", 403, "Access denied to project"),

    // ===== MEMBER =====
    PROJECT_MEMBER_ALREADY_EXISTS("PROJECT_409_MEMBER_ALREADY_EXISTS", 409, "Member already exists in project"),
    PROJECT_MEMBER_NOT_FOUND("PROJECT_404_MEMBER_NOT_FOUND", 404, "Project member not found"),
    PROJECT_MEMBER_ROLE_INVALID("PROJECT_400_MEMBER_ROLE_INVALID", 400, "Invalid member role"),

    // ===== STATE =====
    PROJECT_INVALID_STATUS("PROJECT_400_INVALID_STATUS", 400, "Invalid project status"),
    PROJECT_CLOSED("PROJECT_409_PROJECT_CLOSED", 409, "Project is already closed"),
    PROJECT_NOT_ACTIVE("PROJECT_400_PROJECT_NOT_ACTIVE", 400, "Project is not active"),

    // ===== RELATION =====
    PROJECT_HAS_TASKS("PROJECT_409_HAS_TASKS", 409, "Project still has tasks"),
    PROJECT_HAS_MEMBERS("PROJECT_409_HAS_MEMBERS", 409, "Project still has members"),

    // ===== DATE =====
    PROJECT_INVALID_DATE_RANGE("PROJECT_400_INVALID_DATE_RANGE", 400, "Invalid project date range"),
    PROJECT_START_AFTER_END("PROJECT_400_START_AFTER_END", 400, "Start date must be before end date");

    private final String code;
    private final int status;
    private final String message;

    ProjectErrorCode(String code, int status, String message) {
        this.code = code;
        this.status = status;
        this.message = message;
    }

    public String getCode() { return code; }
    public int getStatus() { return status; }
    public String getMessage() { return message; }
}
