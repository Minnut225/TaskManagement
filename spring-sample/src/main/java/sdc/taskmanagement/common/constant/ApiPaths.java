package sdc.taskmanagement.common.constant;

public final class ApiPaths {

    private ApiPaths() {}

    public static final String BASE = "/api/v1";

    // ===== AUTH =====
    public static final String AUTH = BASE + "/auth";
    public static final String LOGIN = "/login";
    public static final String REGISTER = "/register";
    public static final String CHANGE_PASSWORD = "/change-password";
    public static final String REFRESH = "/refresh";
    public static final String LOGOUT = "/logout";

    // ===== USER =====
    public static final String USER = BASE + "/users";
    public static final String USER_BY_ID = "/{userId}";
    public static final String SEARCH = "/search";
    public static final String IMPORT = "/import";

    // ===== TASK =====
    public static final String TASKS = BASE + "/tasks";
    public static final String TASK_BY_ID = "/{taskId}";
    public static final String TASK_ASSIGNMENT = "/{taskId}/assignments";
    public static final String TASK_ASSIGNMENT_BY_ID = "/{taskId}/assignments/{assignmentId}";
    public static final String TASK_LABELS = "/{taskId}/labels";
    public static final String TASK_COMMENT = "/{taskId}/comments";
    public static final String TASK_COMMENT_BY_ID = "/{taskId}/comments/{commentId}";
    public static final String ASSIGNMENT = "/assignments";

    // ===== COMMENT =====
    public static final String COMMENTS = BASE + "/comments";
    public static final String COMMENT_BY_ID = "/{commentId}";

    // ===== PROJECT =====
    public static final String PROJECTS = BASE + "/projects";
    public static final String PROJECT_SEARCH = "/search";
    public static final String PROJECT_BY_ID = "/{projectId}";
    public static final String PROJECT_MEMBERS = "/{projectId}/members";
    public static final String PROJECT_STATUS = "/{projectId}/status";
    public static final String PROJECT_MEMBER_BY_USER = "/{projectId}/members/{userId}";
    public static final String PROJECT_MEMBER_ROLE = "/{projectId}/members/{userId}/role";
    public static final String PROJECT_MEMBER_LEAVE = "/{projectId}/members/leave";
    public static final String PROJECT_MEMBER_SEARCH = "/{projectId}/members/search";

    // ===== LABEL =====
    public static final String LABELS = BASE + "/labels";
    public static final String LABEL_BY_ID = "/{labelId}";
    public static final String PROJECT_LABELS = "/{projectId}/labels";

    // ===== EMAIL =====
    public static final String EMAILS = BASE + "/emails";
    public static final String EMAIL_BY_ID = "/{emailId}";
    public static final String EMAIL_SEND = "/send";

    // ===== EMAIL TEMPLATE =====
    public static final String EMAIL_TEMPLATES = BASE + "/email-templates";

    // ===== SYSTEM LOG =====
    public static final String SYSTEM_LOGS = BASE + "/systemLogs";
    public static final String PROJECT_TASKS = "/{projectId}/tasks";
    public static final String PROJECT_SEARCH_TASKS = "/{projectId}/tasks/search";
}
