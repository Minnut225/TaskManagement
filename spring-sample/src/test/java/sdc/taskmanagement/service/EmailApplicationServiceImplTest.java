package sdc.taskmanagement.service;

import com.fasterxml.jackson.databind.ObjectMapper;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.validation.EmailSchemaValidator;
import sdc.taskmanagement.config.EmailTemplateCacheProperties;
import sdc.taskmanagement.config.SendGridClient;
import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.dto.template.EmailTemplateRenderResult;
import sdc.taskmanagement.entity.EmailLog;
import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.enums.CommonErrorCode;
import sdc.taskmanagement.enums.EmailErrorCode;
import sdc.taskmanagement.enums.EmailStatus;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.model.SystemAnnouncementEmailData;
import sdc.taskmanagement.repository.EmailLogRepository;
import sdc.taskmanagement.service.impl.EmailApplicationServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailApplicationServiceImplTest {

    @Mock
    private EmailSchemaValidator emailSchemaValidator;

    @Mock
    private EmailTemplateService emailTemplateService;

    @Mock
    private EmailTemplateCacheProperties emailTemplateCacheProperties;

    @Mock
    private EmailRenderer emailRenderer;

    @Mock
    private SendGridClient sendGridClient;

    @Mock
    private EmailLogRepository emailLogRepository;

    private EmailApplicationServiceImpl emailApplicationService;

    @BeforeEach
    void setUp() {
        emailApplicationService = new EmailApplicationServiceImpl(
                emailSchemaValidator,
                emailTemplateService,
                emailTemplateCacheProperties,
                emailRenderer,
                sendGridClient,
                emailLogRepository,
                new ObjectMapper()
        );
    }

    @Test
    void processEmails_shouldResolveAndSendAllSupportedTypes() {
        List<EmailFlowCase> cases = List.of(
                new EmailFlowCase(
                        EmailType.PROJECT_INVITE,
                        Map.of(
                                "recipientName", "Member",
                                "fullname", "Member Fullname",
                                "projectName", "Portal",
                                "role", "Member",
                                "projectUrl", "https://example.com/projects/1"
                        ),
                        "schemas/email/add-member-to-project-email-data.schema.json",
                        "project-invite",
                        "Project invite"
                ),
                new EmailFlowCase(
                        EmailType.SYSTEM_ANNOUNCEMENT,
                        Map.of("message", "Maintenance tonight"),
                        "schemas/email/system-announcement-email-data.schema.json",
                        "system-announcement",
                        "System announcement"
                ),
                new EmailFlowCase(
                        EmailType.REGISTRATION,
                        Map.of(
                                "fullName", "Alice Smith",
                                "username", "alice",
                                "email", "alice@example.com",
                                "temporaryPassword", "Temp#123",
                                "changePasswordUrl", "https://example.com/change-password"
                        ),
                        "schemas/email/registration-email-data.schema.json",
                        "registration",
                        "Registration"
                ),
                new EmailFlowCase(
                        EmailType.TASK_STATUS_UPDATE,
                        Map.of(
                                "pmName", "PM",
                                "memberName", "Member",
                                "taskName", "Task 1",
                                "oldStatus", "OPEN",
                                "newStatus", "DONE",
                                "updateTime", "2026-04-22T10:00:00Z",
                                "projectDashboardUrl", "https://example.com/projects/1"
                        ),
                        "schemas/email/update-task-status-email-data.schema.json",
                        "update-task-status",
                        "Task status update"
                ),
                new EmailFlowCase(
                        EmailType.TASK_ASSIGNMENT,
                        Map.of(
                                "memberName", "Member",
                                "taskName", "Task 2",
                                "projectName", "Portal",
                                "dueDate", "2026-05-01",
                                "taskDescription", "Description",
                                "taskUrl", "https://example.com/tasks/2"
                        ),
                        "schemas/email/task-assignment-email-data.schema.json",
                        "task-assignment",
                        "Task assignment"
                )
        );

        for (EmailFlowCase emailFlowCase : cases) {
            assertProcessEmails(emailFlowCase);
            clearInvocations(emailSchemaValidator, emailTemplateService, sendGridClient, emailLogRepository);
        }
    }

    @Test
    void processEmails_shouldThrowWhenRequestInvalid() {
        SendEmailRequest request = new SendEmailRequest(null, null, List.of());
        UUID batchId = UUID.randomUUID();

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.processEmails(request, batchId));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);

        verifyNoInteractions(emailSchemaValidator, emailTemplateService, sendGridClient, emailLogRepository);
    }

    @Test
    void processEmails_shouldThrowWhenRequestIsNull() {
        UUID batchId = UUID.randomUUID();

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.processEmails(null, batchId));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);

        verifyNoInteractions(emailSchemaValidator, emailTemplateService, sendGridClient, emailLogRepository);
    }

    @Test
    void processEmails_shouldThrowWhenPayloadIsNull() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                null,
                List.of("member@example.com")
        );
        UUID batchId = UUID.randomUUID();

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.processEmails(request, batchId));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);

        verifyNoInteractions(emailSchemaValidator, emailTemplateService, sendGridClient, emailLogRepository);
    }

    @Test
    void processEmails_shouldThrowWhenRecipientsAreNull() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                Map.of("message", "Maintenance tonight"),
                null
        );
        UUID batchId = UUID.randomUUID();

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.processEmails(request, batchId));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);

        verifyNoInteractions(emailSchemaValidator, emailTemplateService, sendGridClient, emailLogRepository);
    }

    @Test
    void processEmails_shouldThrowWhenRecipientIsBlank() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                Map.of("message", "Maintenance tonight"),
                List.of("", "member@example.com")
        );
        UUID batchId = UUID.randomUUID();

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.processEmails(request, batchId));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);

        verifyNoInteractions(emailSchemaValidator, emailTemplateService, sendGridClient, emailLogRepository);
    }

    @Test
    void processEmails_shouldPersistFailedLogWithoutThrowingWhenProviderFails() {
        UUID batchId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        Map<String, Object> payload = Map.of("message", "Maintenance tonight");
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                payload,
                List.of("member@example.com")
        );

        doNothing().when(emailSchemaValidator).validate(any(), any());
        when(emailTemplateService.resolveAndRender(eq(EmailType.SYSTEM_ANNOUNCEMENT), eq("system-announcement"), any()))
                .thenReturn(new EmailTemplateRenderResult(templateId, "System announcement", "<html>ok</html>", 1));

        String longMessage = "x".repeat(4105);
        doThrow(new RuntimeException(longMessage)).when(sendGridClient)
                .send("member@example.com", "System announcement", "<html>ok</html>");
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatCode(() -> emailApplicationService.processEmails(request, batchId))
                .doesNotThrowAnyException();

        verify(sendGridClient, times(1)).send(any(), any(), any());
        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository, times(2)).save(captor.capture());
        EmailLog failed = captor.getValue();
        assertThat(failed.getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(failed.getErrorMessage()).hasSize(4000);
        assertThat(failed.getSentAt()).isNull();
        assertThat(failed.getTemplateId()).isEqualTo(templateId);
        assertThat(failed.getRetryCount()).isEqualTo(1);
        assertThat(failed.getNextRetryAt()).isNotNull();
    }

    @Test
    void processEmails_shouldUseCachedTemplateWhenFeatureFlagIsEnabled() {
        UUID batchId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        Map<String, Object> payload = Map.of("message", "Maintenance tonight");
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                payload,
                List.of("member@example.com")
        );
        EmailTemplate template = buildTemplate(
                EmailType.SYSTEM_ANNOUNCEMENT,
                "System announcement",
                "<p>Cached [[${message}]]</p>",
                templateId,
                7
        );

        when(emailTemplateCacheProperties.isUseCache()).thenReturn(true);
        doNothing().when(emailSchemaValidator).validate(any(), any());
        when(emailTemplateService.getTemplateWithCache(EmailType.SYSTEM_ANNOUNCEMENT.name()))
                .thenReturn(template);
        when(emailRenderer.renderInlineTemplate(eq(template.getContent()), any()))
                .thenReturn("<p>Cached Maintenance tonight</p>");
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.processEmails(request, batchId);

        verify(emailTemplateService).getTemplateWithCache(EmailType.SYSTEM_ANNOUNCEMENT.name());
        verify(emailTemplateService, never()).resolveAndRender(any(), any(), any());
        verify(emailRenderer).renderInlineTemplate(eq(template.getContent()), any());
        verify(sendGridClient).send("member@example.com", "System announcement", "<p>Cached Maintenance tonight</p>");
    }

    @Test
    void validateEmailsRequest_shouldPassForAllSupportedTypes() {
        List<EmailFlowCase> cases = List.of(
                new EmailFlowCase(
                        EmailType.PROJECT_INVITE,
                        Map.of(
                                "recipientName", "Member",
                                "fullname", "Member Fullname",
                                "projectName", "Portal",
                                "role", "Member",
                                "projectUrl", "https://example.com/projects/1"
                        ),
                        "schemas/email/add-member-to-project-email-data.schema.json",
                        "project-invite",
                        "Project invite"
                ),
                new EmailFlowCase(
                        EmailType.SYSTEM_ANNOUNCEMENT,
                        Map.of("message", "Maintenance tonight"),
                        "schemas/email/system-announcement-email-data.schema.json",
                        "system-announcement",
                        "System announcement"
                ),
                new EmailFlowCase(
                        EmailType.REGISTRATION,
                        Map.of(
                                "fullName", "Alice Smith",
                                "username", "alice",
                                "email", "alice@example.com",
                                "temporaryPassword", "Temp#123",
                                "changePasswordUrl", "https://example.com/change-password"
                        ),
                        "schemas/email/registration-email-data.schema.json",
                        "registration",
                        "Registration"
                ),
                new EmailFlowCase(
                        EmailType.TASK_STATUS_UPDATE,
                        Map.of(
                                "pmName", "PM",
                                "memberName", "Member",
                                "taskName", "Task 1",
                                "oldStatus", "OPEN",
                                "newStatus", "DONE",
                                "updateTime", "2026-04-22T10:00:00Z",
                                "projectDashboardUrl", "https://example.com/projects/1"
                        ),
                        "schemas/email/update-task-status-email-data.schema.json",
                        "update-task-status",
                        "Task status update"
                ),
                new EmailFlowCase(
                        EmailType.TASK_ASSIGNMENT,
                        Map.of(
                                "memberName", "Member",
                                "taskName", "Task 2",
                                "projectName", "Portal",
                                "dueDate", "2026-05-01",
                                "taskDescription", "Description",
                                "taskUrl", "https://example.com/tasks/2"
                        ),
                        "schemas/email/task-assignment-email-data.schema.json",
                        "task-assignment",
                        "Task assignment"
                )
        );

        for (EmailFlowCase emailFlowCase : cases) {
            doNothing().when(emailSchemaValidator).validate(any(), any());

            SendEmailRequest request = new SendEmailRequest(
                    emailFlowCase.emailType(),
                    emailFlowCase.payload(),
                    List.of("member@example.com")
            );

            assertThatCode(() -> emailApplicationService.validateEmailsRequest(request))
                    .doesNotThrowAnyException();

            ArgumentCaptor<String> schemaPathCaptor = ArgumentCaptor.forClass(String.class);
            verify(emailSchemaValidator).validate(schemaPathCaptor.capture(), eq(emailFlowCase.payload()));
            assertThat(schemaPathCaptor.getValue()).isEqualTo(emailFlowCase.schemaPath());

            clearInvocations(emailSchemaValidator);
        }
    }

    @Test
    void validateEmailsRequest_shouldThrowWhenRequestIsNull() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailApplicationService.validateEmailsRequest(null)
        );
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        verifyNoInteractions(emailSchemaValidator);
    }

    @Test
    void validateEmailsRequest_shouldThrowWhenEmailTypeIsNull() {
        SendEmailRequest request = new SendEmailRequest(
                null,
                Map.of("message", "test"),
                List.of("member@example.com")
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailApplicationService.validateEmailsRequest(request)
        );
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        verifyNoInteractions(emailSchemaValidator);
    }

    @Test
    void validateEmailsRequest_shouldThrowWhenPayloadIsNull() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                null,
                List.of("member@example.com")
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailApplicationService.validateEmailsRequest(request)
        );
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        verifyNoInteractions(emailSchemaValidator);
    }

    @Test
    void validateEmailsRequest_shouldThrowWhenRecipientsAreNull() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                Map.of("message", "test"),
                null
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailApplicationService.validateEmailsRequest(request)
        );
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        verifyNoInteractions(emailSchemaValidator);
    }

    @Test
    void validateEmailsRequest_shouldThrowWhenRecipientsAreEmpty() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                Map.of("message", "test"),
                List.of()
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailApplicationService.validateEmailsRequest(request)
        );
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        verifyNoInteractions(emailSchemaValidator);
    }

    @Test
    void validateEmailsRequest_shouldThrowWhenRecipientIsBlank() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                Map.of("message", "test"),
                List.of("", "member@example.com")
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailApplicationService.validateEmailsRequest(request)
        );
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        verifyNoInteractions(emailSchemaValidator);
    }

    @Test
    void validateEmailsRequest_shouldPropagateSchemaValidationFailure() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                Map.of("bad", "payload"),
                List.of("member@example.com")
        );

        doThrow(new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT))
                .when(emailSchemaValidator).validate(any(), any());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> emailApplicationService.validateEmailsRequest(request)
        );
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);

        verify(emailSchemaValidator).validate(eq("schemas/email/system-announcement-email-data.schema.json"), eq(request.payload()));
    }

    @Test
    void sendFromLog_shouldMarkSentAndPersistSuccess() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailStatus.PENDING,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.sendFromLog(emailLog);

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());
        EmailLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EmailStatus.SENT);
        assertThat(saved.getSentAt()).isNotNull();
        assertThat(saved.getRetryCount()).isZero();
        assertThat(saved.getNextRetryAt()).isNull();
        assertThat(saved.getErrorMessage()).isNull();
    }

    @Test
    void sendFromLog_shouldScheduleFirstRetryOnFailure() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailStatus.PENDING,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );
        String longMessage = "x".repeat(4105);
        doThrow(new RuntimeException(longMessage)).when(sendGridClient)
                .send("member@example.com", "System announcement", emailLog.getTemplateSnapshot());
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.sendFromLog(emailLog);

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());
        EmailLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(saved.getRetryCount()).isEqualTo(1);
        assertThat(saved.getNextRetryAt()).isNotNull();
        assertThat(saved.getSentAt()).isNull();
        assertThat(saved.getErrorMessage()).hasSize(4000);
    }

    @Test
    void sendFromLog_shouldMarkDeadWhenRetryLimitReached() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailStatus.FAILED,
                "old error",
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );
        emailLog.setRetryCount(2);
        emailLog.setMaxRetry(3);
        String longMessage = "x".repeat(4105);
        doThrow(new RuntimeException(longMessage)).when(sendGridClient)
                .send("member@example.com", "System announcement", emailLog.getTemplateSnapshot());
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.sendFromLog(emailLog);

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());
        EmailLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EmailStatus.DEAD);
        assertThat(saved.getRetryCount()).isEqualTo(3);
        assertThat(saved.getNextRetryAt()).isNull();
        assertThat(saved.getSentAt()).isNull();
        assertThat(saved.getErrorMessage()).hasSize(4000);
    }

    @Test
    void sendFromLog_shouldDelegateFromSendAsync() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailStatus.PENDING,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.sendAsync(emailLog);

        verify(sendGridClient).send("member@example.com", "System announcement", emailLog.getTemplateSnapshot());
        verify(emailLogRepository).save(any(EmailLog.class));
    }

    @Test
    void sendFromLog_shouldThrowWhenEmailLogIsNull() {
        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.sendFromLog(null));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
    }

    @Test
    void sendFromLog_shouldThrowWhenRecipientEmailIsBlank() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                " ",
                "System announcement",
                EmailStatus.PENDING,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.sendFromLog(emailLog));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
    }

    @Test
    void sendFromLog_shouldThrowWhenSubjectIsBlank() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                " ",
                EmailStatus.PENDING,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.sendFromLog(emailLog));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
    }

    @Test
    void sendFromLog_shouldThrowWhenTemplateSnapshotIsBlank() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailStatus.PENDING,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );
        emailLog.setTemplateSnapshot(" ");

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.sendFromLog(emailLog));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
    }

    @Test
    void sendFromLog_shouldSetNullErrorMessageWhenProviderMessageMissing() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailStatus.PENDING,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );
        doThrow(new RuntimeException((String) null)).when(sendGridClient)
                .send("member@example.com", "System announcement", emailLog.getTemplateSnapshot());
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.sendFromLog(emailLog);

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());
        EmailLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(saved.getRetryCount()).isEqualTo(1);
        assertThat(saved.getErrorMessage()).isNull();
    }

    @Test
    void sendFromLog_shouldUseDefaultMaxRetryAndExponentialBackoff() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailStatus.FAILED,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );
        emailLog.setRetryCount(1);
        emailLog.setMaxRetry(null);
        doThrow(new RuntimeException("boom")).when(sendGridClient)
                .send("member@example.com", "System announcement", emailLog.getTemplateSnapshot());
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.sendFromLog(emailLog);

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());
        EmailLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(saved.getRetryCount()).isEqualTo(2);
        assertThat(saved.getErrorMessage()).isEqualTo("boom");
        assertThat(saved.getLastAttemptAt()).isNotNull();
        assertThat(saved.getNextRetryAt()).isNotNull();
        assertThat(Duration.between(saved.getLastAttemptAt(), saved.getNextRetryAt())).isEqualTo(Duration.ofSeconds(240));
    }

    @Test
    void sendFromLog_shouldInitializeRetryCountWhenRetryCountIsNull() {
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailStatus.PENDING,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z")
        );
        emailLog.setRetryCount(null);
        doThrow(new RuntimeException("boom")).when(sendGridClient)
                .send("member@example.com", "System announcement", emailLog.getTemplateSnapshot());
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.sendFromLog(emailLog);

        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository).save(captor.capture());
        EmailLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(saved.getRetryCount()).isEqualTo(1);
        assertThat(saved.getNextRetryAt()).isNotNull();
        assertThat(Duration.between(saved.getLastAttemptAt(), saved.getNextRetryAt())).isEqualTo(Duration.ofMinutes(1));
    }

    @Test
    void processEmails_shouldThrowInternalErrorWhenInitialPersistFails() {
        UUID batchId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        Map<String, Object> payload = Map.of("message", "Maintenance tonight");
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                payload,
                List.of("member@example.com")
        );

        doNothing().when(emailSchemaValidator).validate(any(), any());
        when(emailTemplateService.resolveAndRender(eq(EmailType.SYSTEM_ANNOUNCEMENT), eq("system-announcement"), any()))
                .thenReturn(new EmailTemplateRenderResult(templateId, "System announcement", "<html>ok</html>", 1));
        when(emailLogRepository.save(any(EmailLog.class))).thenThrow(new RuntimeException("db down"));

        BusinessException exception = assertThrows(BusinessException.class, () -> emailApplicationService.processEmails(request, batchId));
        assertThat(exception.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_ERROR);

        verify(sendGridClient, times(0)).send(any(), any(), any());
    }

    @Test
    void resolveEmailDefinition_shouldThrowWhenEmailTypeIsNull() {
        BusinessException exception = assertThrows(BusinessException.class, () -> invokePrivate(
                emailApplicationService,
                "resolveEmailDefinition",
                new Class<?>[]{EmailType.class},
                (Object) null
        ));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
    }

    @Test
    void buildEmailData_shouldWrapMapperFailureAsBusinessException() {
        ObjectMapper failingMapper = org.mockito.Mockito.mock(ObjectMapper.class);
        EmailApplicationServiceImpl serviceWithFailingMapper = new EmailApplicationServiceImpl(
                emailSchemaValidator,
                emailTemplateService,
                emailTemplateCacheProperties,
                emailRenderer,
                sendGridClient,
                emailLogRepository,
                failingMapper
        );
        doThrow(new IllegalArgumentException("invalid payload"))
                .when(failingMapper)
                .convertValue(any(), eq(SystemAnnouncementEmailData.class));

        Map<String, Object> payload = Map.of("message", "bad");
        Class<?>[] parameterTypes = new Class<?>[]{Map.class, Class.class};
        Object targetArgument = SystemAnnouncementEmailData.class;

        BusinessException exception = assertThrows(BusinessException.class, () -> invokePrivate(
                serviceWithFailingMapper,
                "buildEmailData",
                parameterTypes,
                payload,
                targetArgument
        ));
        assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
    }

    private void assertProcessEmails(EmailFlowCase emailFlowCase) {
        UUID batchId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        SendEmailRequest request = new SendEmailRequest(
                emailFlowCase.emailType(),
                emailFlowCase.payload(),
                List.of("member@example.com")
        );

        doNothing().when(emailSchemaValidator).validate(any(), any());
        when(emailTemplateService.resolveAndRender(eq(emailFlowCase.emailType()), eq(emailFlowCase.templateName()), any()))
                .thenReturn(new EmailTemplateRenderResult(templateId, emailFlowCase.subject(), "<html>ok</html>", 1));
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        emailApplicationService.processEmails(request, batchId);

        ArgumentCaptor<String> schemaPathCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailSchemaValidator).validate(schemaPathCaptor.capture(), eq(emailFlowCase.payload()));
        assertThat(schemaPathCaptor.getValue()).isEqualTo(emailFlowCase.schemaPath());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> variablesCaptor = ArgumentCaptor.forClass((Class<Map<String, Object>>) (Class<?>) Map.class);
        verify(emailTemplateService).resolveAndRender(eq(emailFlowCase.emailType()), eq(emailFlowCase.templateName()), variablesCaptor.capture());
        Map<String, Object> variables = variablesCaptor.getValue();
        assertThat(variables).containsAllEntriesOf(emailFlowCase.payload());

        verify(sendGridClient).send("member@example.com", emailFlowCase.subject(), "<html>ok</html>");
        ArgumentCaptor<EmailLog> captor = ArgumentCaptor.forClass(EmailLog.class);
        verify(emailLogRepository, times(2)).save(captor.capture());
        EmailLog saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(EmailStatus.SENT);
        assertThat(saved.getSentAt()).isNotNull();
        assertThat(saved.getBatchId()).isEqualTo(batchId);
        assertThat(saved.getPayload()).isEqualTo(emailFlowCase.payload());
        assertThat(saved.getTemplateId()).isEqualTo(templateId);
        assertThat(saved.getRetryCount()).isZero();
        assertThat(saved.getNextRetryAt()).isNull();
    }

    private static EmailLog createEmailLog(
            UUID id,
            String recipientEmail,
            String subject,
            EmailStatus status,
            String errorMessage,
            UUID batchId,
            OffsetDateTime createdAt
    ) {
        EmailLog emailLog = new EmailLog();
        emailLog.setId(id);
        emailLog.setRecipientEmail(recipientEmail);
        emailLog.setSubject(subject);
        emailLog.setEmailType(EmailType.SYSTEM_ANNOUNCEMENT);
        emailLog.setPayload(Map.of("message", subject));
        emailLog.setTemplateId(UUID.randomUUID());
        emailLog.setTemplateSnapshot("<html>" + subject + "</html>");
        emailLog.setTemplateVersion(1);
        emailLog.setStatus(status);
        emailLog.setErrorMessage(errorMessage);
        emailLog.setBatchId(batchId);
        emailLog.setCreatedAt(createdAt);
        emailLog.setSentAt(null);
        emailLog.setRetryCount(0);
        emailLog.setMaxRetry(3);
        emailLog.setNextRetryAt(null);
        emailLog.setLastAttemptAt(null);
        return emailLog;
    }

    private static EmailTemplate buildTemplate(
            EmailType emailType,
            String subject,
            String content,
            UUID templateId,
            int version
    ) {
        EmailTemplate template = new EmailTemplate();
        template.setEmailType(emailType);
        template.setSubject(subject);
        template.setContent(content);
        template.setTemplateId(templateId);
        template.setVersion(version);
        template.setIsActive(Boolean.TRUE);
        return template;
    }

    private record EmailFlowCase(
            EmailType emailType,
            Map<String, Object> payload,
            String schemaPath,
            String templateName,
            String subject
    ) {
    }

    private void invokePrivate(Object target, String methodName, Class<?>[] parameterTypes, Object... args) {
        try {
            Method method = target.getClass().getDeclaredMethod(methodName, parameterTypes);
            method.setAccessible(true);
            method.invoke(target, args);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException(cause);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}