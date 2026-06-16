package sdc.taskmanagement.config;

import lombok.Getter;
import lombok.Setter;
import sdc.taskmanagement.enums.EmailType;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * SendGrid configuration properties.
 * @version 1.0
 * @author Thanh
 */
@Component
@ConfigurationProperties(prefix = "app.email.sendgrid")
@Getter
@Setter
public class SendGridProperties {

    private String apiKey;
    private String fromEmail;
    private String fromName;
    private Templates templates = new Templates();

    @Getter
    @Setter
    public static class Templates {
        private String projectInvite;
        private String systemAnnouncement;
        private String registration;
        private String taskStatusUpdate;
        private String taskAssignment;

        public String get(String templateKey) {
            if (!StringUtils.hasText(templateKey)) {
                return null;
            }
            try {
                return switch (EmailType.valueOf(templateKey)) {
                    case REGISTRATION -> registration;
                    case PROJECT_INVITE -> projectInvite;
                    case SYSTEM_ANNOUNCEMENT -> systemAnnouncement;
                    case TASK_ASSIGNMENT -> taskAssignment;
                    case TASK_STATUS_UPDATE -> taskStatusUpdate;
                };
            } catch (IllegalArgumentException ex) {
                return null;
            }
        }
    }
}


