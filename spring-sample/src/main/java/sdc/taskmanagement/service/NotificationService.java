package sdc.taskmanagement.service;

import java.util.UUID;

import sdc.taskmanagement.dto.email_log.EmailRecord;
import sdc.taskmanagement.dto.email_log.EmailSearchData;
import sdc.taskmanagement.dto.email_log.EmailSearchRequest;
import sdc.taskmanagement.dto.email_log.UpdateEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailResponse;

public interface NotificationService {
    SendEmailResponse sendEmail(SendEmailRequest request);

    EmailSearchData searchEmails(EmailSearchRequest request);

    EmailRecord updateEmail(UUID emailId, UpdateEmailRequest request);
}
