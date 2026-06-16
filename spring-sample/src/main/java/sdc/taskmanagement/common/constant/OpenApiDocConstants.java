package sdc.taskmanagement.common.constant;

/**
 * Constants for reusable OpenAPI component references.
 * @version 1.0
 * @author Thanh
 */
public final class OpenApiDocConstants {

    private OpenApiDocConstants() {
    }

    public static final String SECURITY_SCHEME_BEARER = "bearerAuth";

    public static final String RESPONSE_BAD_REQUEST = "#/components/responses/BadRequest";
    public static final String RESPONSE_VALIDATION_ERROR = "#/components/responses/ValidationError";
    public static final String RESPONSE_CONFLICT = "#/components/responses/Conflict";
    public static final String RESPONSE_UNAUTHORIZED = "#/components/responses/Unauthorized";
    public static final String RESPONSE_FORBIDDEN = "#/components/responses/Forbidden";
    public static final String RESPONSE_NOT_FOUND = "#/components/responses/NotFound";
    public static final String RESPONSE_INTERNAL_SERVER_ERROR = "#/components/responses/InternalServerError";

    public static final String RESPONSE_AUTH_LOGIN_FAILED = "#/components/responses/AuthLoginFailed";
    public static final String RESPONSE_AUTH_UNAUTHORIZED = "#/components/responses/AuthUnauthorized";

    public static final String RESPONSE_USER_NOT_FOUND = "#/components/responses/UserNotFound";
    public static final String RESPONSE_USER_INVALID_PASSWORD = "#/components/responses/UserInvalidPassword";
    public static final String RESPONSE_USER_PASSWORD_DUPLICATE = "#/components/responses/UserPasswordDuplicate";
    public static final String RESPONSE_USER_USERNAME_EXISTS = "#/components/responses/UserUsernameExists";
    public static final String RESPONSE_USER_EMAIL_EXISTS = "#/components/responses/UserEmailExists";

    public static final String RESPONSE_PROJECT_NOT_FOUND = "#/components/responses/ProjectNotFound";
    public static final String RESPONSE_PROJECT_DUPLICATE_NAME = "#/components/responses/ProjectDuplicateName";

    public static final String RESPONSE_PROJECT_ACCESS_DENIED = "#/components/responses/ProjectAccessDenied";
    public static final String RESPONSE_PROJECT_INVALID_STATUS = "#/components/responses/ProjectInvalidStatus";
    public static final String RESPONSE_PROJECT_INVALID_INPUT = "#/components/responses/ProjectInvalidInput";
    public static final String RESPONSE_PROJECT_INVALID_DATE_RANGE = "#/components/responses/ProjectInvalidDateRange";

    public static final String RESPONSE_LABEL_NOT_FOUND = "#/components/responses/LabelNotFound";
    public static final String RESPONSE_LABEL_DUPLICATE_NAME = "#/components/responses/LabelDuplicateName";
    public static final String RESPONSE_LABEL_INVALID_INPUT = "#/components/responses/LabelInvalidInput";
    public static final String RESPONSE_LABEL_ACCESS_DENIED = "#/components/responses/LabelAccessDenied";
    public static final String RESPONSE_LABEL_PROJECT_NOT_FOUND = "#/components/responses/LabelProjectNotFound";

    public static final String RESPONSE_TASK_INVALID_INPUT = "#/components/responses/TaskInvalidInput";
    public static final String RESPONSE_TASK_FORBIDDEN = "#/components/responses/TaskForbidden";
}

