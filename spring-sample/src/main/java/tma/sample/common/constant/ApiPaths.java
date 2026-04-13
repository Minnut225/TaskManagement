package tma.sample.common.constant;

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
    public static final String SEARCH = "/search";
    public static final String IMPORT = "/import";

    // ===== TASK =====
    public static final String TASKS = BASE + "/tasks";
    public static final String TASK_BY_ID = "/{taskId}";
    public static final String TASK_ASSIGNMENT = "/{taskId}/assignments";
    public static final String TASK_ASSIGNMENT_BY_ID = "/{taskId}/assignments/{assignmentId}";

    // ===== PROJECT =====
    public static final String PROJECTS = BASE + "/projects";
    public static final String PROJECT_SEARCH = "/search";
    public static final String PROJECT_BY_ID = "/{projectId}";
    public static final String PROJECT_MEMBERS = "/{projectId}/members";
}
