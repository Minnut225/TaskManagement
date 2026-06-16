package sdc.taskmanagement.common.enums;

import org.junit.jupiter.api.Test;

import sdc.taskmanagement.common.exception.BaseErrorCode;
import sdc.taskmanagement.enums.*;

import static org.assertj.core.api.Assertions.assertThat;

class EnumsTest {

    @Test
    void actionType_shouldHaveAllValues() {
        assertThat(ActionType.values()).containsExactly(
                ActionType.PROJECT_CREATED,
                ActionType.PROJECT_UPDATED,
                ActionType.PROJECT_STATUS_CHANGED,
                ActionType.PROJECT_DELETED,
                ActionType.PROJECT_MEMBER_ADDED,
                ActionType.PROJECT_MEMBER_REMOVED,
                ActionType.PROJECT_MEMBER_ROLE_CHANGED,
                ActionType.PROJECT_MEMBER_LEFT,
                ActionType.TASK_CREATED,
                ActionType.TASK_UPDATED,
                ActionType.TASK_DELETED,
                ActionType.TASK_ASSIGNED,
                ActionType.TASK_UNASSIGNED,
                ActionType.LABEL_CREATED,
                ActionType.LABEL_UPDATED,
                ActionType.LABEL_DELETED,
                ActionType.TASK_LABEL_ASSIGNED,
                ActionType.TASK_LABEL_UNASSIGNED,
                ActionType.COMMENT_CREATED,
                ActionType.COMMENT_UPDATED,
                ActionType.COMMENT_DELETED,
                ActionType.SYSTEM_ERROR,
                ActionType.SYSTEM_JOB_EXECUTED
        );
        assertThat(ActionType.valueOf("TASK_CREATED")).isEqualTo(ActionType.TASK_CREATED);
    }

    @Test
    void entityType_shouldHaveAllValues() {
        assertThat(EntityType.values()).containsExactly(
                EntityType.USER,
                EntityType.PROJECT,
                EntityType.TASK
        );
        assertThat(EntityType.valueOf("TASK")).isEqualTo(EntityType.TASK);
    }

    @Test
    void taskPriority_shouldHaveAllValues() {
        assertThat(TaskPriority.values()).containsExactly(
                TaskPriority.LOW,
                TaskPriority.MEDIUM,
                TaskPriority.HIGH,
                TaskPriority.URGENT
        );
        assertThat(TaskPriority.valueOf("HIGH")).isEqualTo(TaskPriority.HIGH);
    }

    @Test
    void taskStatus_shouldHaveAllValues() {
        assertThat(TaskStatus.values()).containsExactly(
                TaskStatus.TODO,
                TaskStatus.IN_PROGRESS,
                TaskStatus.REVIEW,
                TaskStatus.DONE
                ,TaskStatus.CANCELLED
        );
        assertThat(TaskStatus.valueOf("DONE")).isEqualTo(TaskStatus.DONE);
    }

    @Test
    void userStatus_shouldHaveAllValues() {
        assertThat(UserStatus.values()).containsExactly(
                UserStatus.INACTIVATE,
                UserStatus.ACTIVATE,
                UserStatus.LOCKED
        );
        assertThat(UserStatus.valueOf("ACTIVATE")).isEqualTo(UserStatus.ACTIVATE);
    }

    @Test
    void userRole_shouldHaveAllValues() {
        assertThat(UserRole.values()).containsExactly(
                UserRole.ADMIN,
                UserRole.USER
        );
        assertThat(UserRole.valueOf("ADMIN")).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void projectMemberRole_shouldHaveAllValues() {
        assertThat(ProjectMemberRole.values()).containsExactly(
                ProjectMemberRole.PROJECT_MANAGER,
                ProjectMemberRole.MEMBER
        );
        assertThat(ProjectMemberRole.valueOf("MEMBER")).isEqualTo(ProjectMemberRole.MEMBER);
    }

    @Test
    void projectStatus_shouldHaveAllValues() {
        assertThat(ProjectStatus.values()).containsExactly(
                ProjectStatus.NEW,
                ProjectStatus.IN_PROGRESS,
                ProjectStatus.DONE
        );
        assertThat(ProjectStatus.valueOf("DONE")).isEqualTo(ProjectStatus.DONE);
    }

    @Test
    void emailStatus_shouldHaveAllValues() {
        assertThat(EmailStatus.values()).containsExactly(
                EmailStatus.PENDING,
                EmailStatus.SENT,
                EmailStatus.FAILED,
                EmailStatus.DEAD
        );
        assertThat(EmailStatus.valueOf("SENT")).isEqualTo(EmailStatus.SENT);
    }

    @Test
    void emailType_shouldHaveAllValues() {
        assertThat(EmailType.values()).containsExactly(
                EmailType.PROJECT_INVITE,
                EmailType.SYSTEM_ANNOUNCEMENT,
                EmailType.REGISTRATION,
                EmailType.TASK_STATUS_UPDATE,
                EmailType.TASK_ASSIGNMENT
        );
        assertThat(EmailType.valueOf("REGISTRATION")).isEqualTo(EmailType.REGISTRATION);
    }

    // ======== Error code enums implementing BaseErrorCode ========

    @Test
    void commonErrorCode_shouldImplementBaseErrorCode() {
        assertThat(CommonErrorCode.INTERNAL_ERROR.getCode()).isEqualTo("COMMON_500_INTERNAL_ERROR");
        assertThat(CommonErrorCode.INTERNAL_ERROR.getStatus()).isEqualTo(500);
        assertThat(CommonErrorCode.INTERNAL_ERROR.getMessage()).isEqualTo("Internal server error");

        assertThat(CommonErrorCode.BAD_REQUEST.getCode()).isEqualTo("COMMON_400_BAD_REQUEST");
        assertThat(CommonErrorCode.BAD_REQUEST.getStatus()).isEqualTo(400);

        assertThat(CommonErrorCode.UNAUTHORIZED.getCode()).isEqualTo("COMMON_401_UNAUTHORIZED");
        assertThat(CommonErrorCode.FORBIDDEN.getCode()).isEqualTo("COMMON_403_FORBIDDEN");
        assertThat(CommonErrorCode.NOT_FOUND.getCode()).isEqualTo("COMMON_404_NOT_FOUND");
        assertThat(CommonErrorCode.CONFLICT.getCode()).isEqualTo("COMMON_409_CONFLICT");
        assertThat(CommonErrorCode.VALIDATION_ERROR.getCode()).isEqualTo("COMMON_422_VALIDATION_ERROR");
        assertThat(CommonErrorCode.VALIDATION_INFRASTRUCTURE_ERROR.getCode()).isEqualTo("COMMON_500_VALIDATION_INFRASTRUCTURE_ERROR");
        assertThat(CommonErrorCode.NOT_IMPLEMENTED.getCode()).isEqualTo("COMMON_501_NOT_IMPLEMENTED");
        assertThat(CommonErrorCode.FILE_EMPTY.getCode()).isEqualTo("COMMON_400_FILE_EMPTY");
        assertThat(CommonErrorCode.INVALID_FILE_TYPE.getCode()).isEqualTo("COMMON_400_INVALID_FILE");
        assertThat(CommonErrorCode.INVALID_CSV_FORMAT.getCode()).isEqualTo("COMMON_400_INVALID_CSV");
        assertThat(CommonErrorCode.INVALID_DATA.getCode()).isEqualTo("COMMON_400_INVALID_DATA");

        assertAllImplementBaseErrorCode(CommonErrorCode.values());
    }

    @Test
    void userErrorCode_shouldImplementBaseErrorCode() {
        assertThat(UserErrorCode.NOT_FOUND.getCode()).isEqualTo("USER_404_NOT_FOUND");
        assertThat(UserErrorCode.NOT_FOUND.getStatus()).isEqualTo(404);
        assertThat(UserErrorCode.NOT_FOUND.getMessage()).isEqualTo("User not found");

        assertThat(UserErrorCode.EMAIL_EXISTS.getCode()).isEqualTo("USER_409_EMAIL_ALREADY_EXISTS");
        assertThat(UserErrorCode.USERNAME_EXISTS.getCode()).isEqualTo("USER_409_USERNAME_ALREADY_EXISTS");
        assertThat(UserErrorCode.FORBIDDEN.getCode()).isEqualTo("USER_403_FORBIDDEN");

        assertAllImplementBaseErrorCode(UserErrorCode.values());
    }

    @Test
    void taskErrorCode_shouldImplementBaseErrorCode() {
        assertThat(TaskErrorCode.NOT_FOUND.getCode()).isEqualTo("TASK_404_NOT_FOUND");
        assertThat(TaskErrorCode.NOT_FOUND.getStatus()).isEqualTo(404);
        assertThat(TaskErrorCode.NOT_FOUND.getMessage()).isEqualTo("Task not found");

        assertThat(TaskErrorCode.NOT_FOUND_ASSIGNMENT.getCode()).isEqualTo("TASK_404_ASSIGNMENT_NOT_FOUND");
        assertThat(TaskErrorCode.NOT_FOUND_LABEL.getCode()).isEqualTo("TASK_404_LABEL_NOT_FOUND");
        assertThat(TaskErrorCode.PARENT_TASK_NOT_FOUND.getCode()).isEqualTo("TASK_404_PARENT_TASK_NOT_FOUND");
        assertThat(TaskErrorCode.NOT_FOUND_COMMENT.getCode()).isEqualTo("TASK_404_COMMENT_NOT_FOUND");
        assertThat(TaskErrorCode.INVALID_INPUT.getCode()).isEqualTo("TASK_400_INVALID_INPUT");
        assertThat(TaskErrorCode.DUPLICATE_TITLE.getCode()).isEqualTo("TASK_409_DUPLICATE_TITLE");
        assertThat(TaskErrorCode.FORBIDDEN.getCode()).isEqualTo("TASK_403_FORBIDDEN");
        assertThat(TaskErrorCode.ALREADY_COMPLETED.getCode()).isEqualTo("TASK_409_ALREADY_COMPLETED");

        assertAllImplementBaseErrorCode(TaskErrorCode.values());
    }

    @Test
    void authErrorCode_shouldImplementBaseErrorCode() {
        assertThat(AuthErrorCode.AUTH_UNAUTHORIZED.getCode()).isEqualTo("AUTH_401_UNAUTHORIZED");
        assertThat(AuthErrorCode.AUTH_UNAUTHORIZED.getStatus()).isEqualTo(401);
        assertThat(AuthErrorCode.AUTH_UNAUTHORIZED.getMessage()).isEqualTo("Unauthorized");

        assertThat(AuthErrorCode.AUTH_INVALID_TOKEN.getCode()).isEqualTo("AUTH_401_INVALID_TOKEN");
        assertThat(AuthErrorCode.AUTH_USER_NOT_FOUND.getCode()).isEqualTo("AUTH_404_USER_NOT_FOUND");
        assertThat(AuthErrorCode.AUTH_LOGIN_FAILED.getCode()).isEqualTo("AUTH_400_LOGIN_FAILED");
        assertThat(AuthErrorCode.AUTH_INVALID_CREDENTIALS.getCode()).isEqualTo("AUTH_400_INVALID_CREDENTIALS");
        assertThat(AuthErrorCode.AUTH_FORBIDDEN.getCode()).isEqualTo("AUTH_403_FORBIDDEN");

        assertAllImplementBaseErrorCode(AuthErrorCode.values());
    }

    @Test
    void emailErrorCode_shouldImplementBaseErrorCode() {
        assertThat(EmailErrorCode.EMAIL_NOT_FOUND.getCode()).isEqualTo("EMAIL_404_NOT_FOUND");
        assertThat(EmailErrorCode.EMAIL_NOT_FOUND.getStatus()).isEqualTo(404);
        assertThat(EmailErrorCode.EMAIL_NOT_FOUND.getMessage()).isEqualTo("Email log not found");

        assertThat(EmailErrorCode.EMAIL_SEND_FAILED.getCode()).isEqualTo("EMAIL_500_SEND_FAILED");
        assertThat(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED.getCode()).isEqualTo("EMAIL_500_TEMPLATE_NOT_CONFIGURED");

        assertAllImplementBaseErrorCode(EmailErrorCode.values());
    }

    @Test
    void labelErrorCode_shouldImplementBaseErrorCode() {
        assertThat(LabelErrorCode.LABEL_NOT_FOUND.getCode()).isEqualTo("LABEL_404_NOT_FOUND");
        assertThat(LabelErrorCode.LABEL_NOT_FOUND.getStatus()).isEqualTo(404);
        assertThat(LabelErrorCode.LABEL_NOT_FOUND.getMessage()).isEqualTo("Label not found");

        assertThat(LabelErrorCode.LABEL_DUPLICATE_NAME.getCode()).isEqualTo("LABEL_409_DUPLICATE_NAME");
        assertThat(LabelErrorCode.LABEL_INVALID_INPUT.getCode()).isEqualTo("LABEL_400_INVALID_INPUT");

        assertAllImplementBaseErrorCode(LabelErrorCode.values());
    }

    @Test
    void projectErrorCode_shouldImplementBaseErrorCode() {
        assertProjectErrorCode(ProjectErrorCode.PROJECT_NOT_FOUND, "PROJECT_404_NOT_FOUND", 404, "Project not found");
        assertProjectErrorCode(ProjectErrorCode.PROJECT_ACCESS_DENIED, "PROJECT_403_ACCESS_DENIED", 403, "Access denied to project");
        assertProjectErrorCode(ProjectErrorCode.PROJECT_INVALID_INPUT, "PROJECT_400_INVALID_INPUT", 400, "Invalid project input");
        assertProjectErrorCode(ProjectErrorCode.PROJECT_INVALID_DATE_RANGE, "PROJECT_400_INVALID_DATE_RANGE", 400, "Invalid project date range");
        assertProjectErrorCode(ProjectErrorCode.PROJECT_MEMBER_NOT_FOUND, "PROJECT_404_MEMBER_NOT_FOUND", 404, "Project member not found");
        assertProjectErrorCode(ProjectErrorCode.PROJECT_MEMBER_ALREADY_EXISTS, "PROJECT_409_MEMBER_ALREADY_EXISTS", 409, "Member already exists in project");

        assertAllImplementBaseErrorCode(ProjectErrorCode.values());
    }

    @Test
    void systemLogErrorCode_shouldImplementBaseErrorCode() {
        assertThat(SystemLogErrorCode.SYSTEM_LOG_INVALID_INPUT.getCode()).isEqualTo("SYSTEM_LOG_400_INVALID_INPUT");
        assertThat(SystemLogErrorCode.SYSTEM_LOG_INVALID_INPUT.getStatus()).isEqualTo(400);
        assertThat(SystemLogErrorCode.SYSTEM_LOG_INVALID_INPUT.getMessage()).isEqualTo("Invalid system log input");

        assertAllImplementBaseErrorCode(SystemLogErrorCode.values());
    }

    // ======== Helper ========

    private void assertAllImplementBaseErrorCode(BaseErrorCode[] values) {
        for (BaseErrorCode value : values) {
            assertThat(value.getCode()).as("%s.code", value).isNotNull();
            assertThat(value.getStatus()).as("%s.status", value).isPositive();
            assertThat(value.getMessage()).as("%s.message", value).isNotNull();
        }
    }

    private void assertProjectErrorCode(ProjectErrorCode code, String expectedCode, int expectedStatus, String expectedMessage) {
        assertThat(code.getCode()).isEqualTo(expectedCode);
        assertThat(code.getStatus()).isEqualTo(expectedStatus);
        assertThat(code.getMessage()).isEqualTo(expectedMessage);
    }
}
