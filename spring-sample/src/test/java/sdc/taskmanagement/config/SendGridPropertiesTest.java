package sdc.taskmanagement.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SendGridPropertiesTest {

    private SendGridProperties properties;
    private SendGridProperties.Templates templates;

    @BeforeEach
    void setUp() {
        properties = new SendGridProperties();
        templates = new SendGridProperties.Templates();
        properties.setTemplates(templates);
    }

    @Test
    void shouldSetAndGetApiKey() {
        properties.setApiKey("my-api-key");
        assertThat(properties.getApiKey()).isEqualTo("my-api-key");
    }

    @Test
    void shouldSetAndGetFromEmail() {
        properties.setFromEmail("noreply@example.com");
        assertThat(properties.getFromEmail()).isEqualTo("noreply@example.com");
    }

    @Test
    void shouldSetAndGetFromName() {
        properties.setFromName("Task Management");
        assertThat(properties.getFromName()).isEqualTo("Task Management");
    }

    @Test
    void templatesGet_shouldReturnRegistrationTemplate() {
        templates.setRegistration("d-registration-template-id");
        assertThat(templates.get("REGISTRATION")).isEqualTo("d-registration-template-id");
    }

    @Test
    void templatesGet_shouldReturnProjectInviteTemplate() {
        templates.setProjectInvite("d-project-invite-template-id");
        assertThat(templates.get("PROJECT_INVITE")).isEqualTo("d-project-invite-template-id");
    }

    @Test
    void templatesGet_shouldReturnSystemAnnouncementTemplate() {
        templates.setSystemAnnouncement("d-announcement-template-id");
        assertThat(templates.get("SYSTEM_ANNOUNCEMENT")).isEqualTo("d-announcement-template-id");
    }

    @Test
    void templatesGet_shouldReturnTaskAssignmentTemplate() {
        templates.setTaskAssignment("d-task-assignment-template-id");
        assertThat(templates.get("TASK_ASSIGNMENT")).isEqualTo("d-task-assignment-template-id");
    }

    @Test
    void templatesGet_shouldReturnTaskStatusUpdateTemplate() {
        templates.setTaskStatusUpdate("d-task-status-update-template-id");
        assertThat(templates.get("TASK_STATUS_UPDATE")).isEqualTo("d-task-status-update-template-id");
    }

    @Test
    void templatesGet_shouldReturnNullForBlankKey() {
        assertThat(templates.get("")).isNull();
        assertThat(templates.get(null)).isNull();
        assertThat(templates.get("  ")).isNull();
    }

    @Test
    void templatesGet_shouldReturnNullForUnknownKey() {
        assertThat(templates.get("UNKNOWN_TYPE")).isNull();
    }
}
