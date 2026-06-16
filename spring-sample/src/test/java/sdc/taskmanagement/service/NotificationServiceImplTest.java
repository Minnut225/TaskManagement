package sdc.taskmanagement.service;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.dto.email_log.EmailRecord;
import sdc.taskmanagement.dto.email_log.EmailSearchData;
import sdc.taskmanagement.dto.email_log.EmailSearchRequest;
import sdc.taskmanagement.dto.email_log.UpdateEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailResponse;
import sdc.taskmanagement.entity.EmailLog;
import sdc.taskmanagement.enums.EmailErrorCode;
import sdc.taskmanagement.enums.EmailStatus;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.repository.EmailLogRepository;
import sdc.taskmanagement.service.impl.NotificationServiceImpl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private EmailApplicationService emailApplicationService;

    @Mock
    private EmailLogRepository emailLogRepository;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @Captor
    private ArgumentCaptor<SendEmailRequest> sendEmailRequestCaptor;

    @Captor
    private ArgumentCaptor<UUID> batchIdCaptor;

    @Captor
    private ArgumentCaptor<Specification<EmailLog>> specificationCaptor;

    @Captor
    private ArgumentCaptor<Pageable> pageableCaptor;

    @Captor
    private ArgumentCaptor<EmailLog> emailLogCaptor;

    @Test
    void sendEmail_shouldDelegateAndReturnQueuedCountAndBatchId() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                Map.of("message", "Maintenance tonight"),
                List.of("a@example.com", "b@example.com")
        );

        SendEmailResponse response = notificationService.sendEmail(request);

        verify(emailApplicationService).processEmails(sendEmailRequestCaptor.capture(), batchIdCaptor.capture());

        assertThat(sendEmailRequestCaptor.getValue()).isEqualTo(request);
        assertThat(batchIdCaptor.getValue()).isNotNull();
        assertThat(response.queuedCount()).isEqualTo(2);
        assertThat(response.batchId()).isEqualTo(batchIdCaptor.getValue());
    }

    @Test
    void searchEmails_shouldUseDefaultsAndMapRecordsWhenRequestIsNull() {
        EmailLog firstLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                null,
                EmailStatus.SENT,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-20T08:00:00Z"),
                OffsetDateTime.parse("2026-04-20T08:10:00Z")
        );
        EmailLog secondLog = createEmailLog(
                UUID.randomUUID(),
                "owner@example.com",
                "Deployment complete",
                EmailType.SYSTEM_ANNOUNCEMENT,
                EmailStatus.FAILED,
                "Provider timeout",
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-20T07:00:00Z"),
                null
        );
        Page<EmailLog> page = new PageImpl<>(
                List.of(firstLog, secondLog),
                PageRequest.of(0, 10, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")),
                2
        );

        when(emailLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<EmailLog>>any(), any(Pageable.class)))
                .thenReturn(page);

        EmailSearchData result = notificationService.searchEmails(null);

        verify(emailLogRepository).findAll(specificationCaptor.capture(), pageableCaptor.capture());

        CriteriaFixtures fixtures = new CriteriaFixtures();
        Specification<EmailLog> specification = specificationCaptor.getValue();
        assertSpecificationDoesNotThrow(specification, fixtures);

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        assertThat(result.items()).hasSize(2);
        assertThat(result.items().get(0).emailType()).isNull();
        assertThat(result.items().get(1).emailType()).isEqualTo(EmailType.SYSTEM_ANNOUNCEMENT.name());
        assertThat(result.items().get(1).status()).isEqualTo(EmailStatus.FAILED);
        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().pageSize()).isEqualTo(10);
        assertThat(result.pagination().total()).isEqualTo(2);
        assertThat(result.pagination().totalPages()).isEqualTo(1);
        assertThat(result.pagination().hasNext()).isFalse();
    }

    @Test
    void searchEmails_shouldUseDefaultSortWhenSortByIsBlank() {
        EmailSearchRequest request = new EmailSearchRequest(
                null,
                null,
                new RequestPagination(3, 4),
                new Sort("   ", "ASC")
        );
        Page<EmailLog> page = new PageImpl<>(
                List.of(),
                PageRequest.of(2, 4, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")),
                0
        );

        when(emailLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<EmailLog>>any(), any(Pageable.class)))
                .thenReturn(page);

        EmailSearchData result = notificationService.searchEmails(request);

        verify(emailLogRepository).findAll(specificationCaptor.capture(), pageableCaptor.capture());

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(4);
        assertThat(pageable.getSort()).isEqualTo(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        assertThat(result.items()).isEmpty();
        assertThat(result.pagination().page()).isEqualTo(3);
        assertThat(result.pagination().pageSize()).isEqualTo(4);
        assertThat(result.pagination().total()).isZero();
        assertThat(result.pagination().totalPages()).isZero();
        assertThat(result.pagination().hasNext()).isFalse();
    }

    @Test
    void searchEmails_shouldReturnSpecificationForEmptyFilterAndNullDates() {
        EmailSearchRequest request = new EmailSearchRequest(
                "   ",
                new EmailSearchRequest.Filter(null, null, null, null, null),
                new RequestPagination(2, 7),
                new Sort("status", "DESC")
        );
        Page<EmailLog> page = new PageImpl<>(
                List.of(),
                PageRequest.of(1, 7, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "status")),
                0
        );

        when(emailLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<EmailLog>>any(), any(Pageable.class)))
                .thenReturn(page);

        EmailSearchData result = notificationService.searchEmails(request);

        verify(emailLogRepository).findAll(specificationCaptor.capture(), pageableCaptor.capture());

        CriteriaFixtures fixtures = new CriteriaFixtures();
        Specification<EmailLog> specification = specificationCaptor.getValue();
        assertSpecificationDoesNotThrow(specification, fixtures);

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(7);
        assertThat(pageable.getSort()).isEqualTo(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "status"));
        assertThat(result.items()).isEmpty();
        assertThat(result.pagination().page()).isEqualTo(2);
        assertThat(result.pagination().pageSize()).isEqualTo(7);
        assertThat(result.pagination().total()).isZero();
        assertThat(result.pagination().totalPages()).isZero();
        assertThat(result.pagination().hasNext()).isFalse();
    }

    @Test
    void searchEmails_shouldApplyKeywordStatusAndDateFilters() {
        OffsetDateTime createdFrom = OffsetDateTime.parse("2026-04-09T08:00:00Z");
        OffsetDateTime createdTo = OffsetDateTime.parse("2026-04-10T08:00:00Z");
        OffsetDateTime sentFrom = OffsetDateTime.parse("2026-04-09T09:00:00Z");
        OffsetDateTime sentTo = OffsetDateTime.parse("2026-04-10T09:00:00Z");
        EmailSearchRequest request = new EmailSearchRequest(
                "  maintenance  ",
                new EmailSearchRequest.Filter(EmailStatus.SENT, createdFrom, createdTo, sentFrom, sentTo),
                new RequestPagination(4, 5),
                new Sort("sentAt", "ASC")
        );
        EmailLog emailLog = createEmailLog(
                UUID.randomUUID(),
                "member@example.com",
                "System announcement",
                EmailType.SYSTEM_ANNOUNCEMENT,
                EmailStatus.SENT,
                null,
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z"),
                OffsetDateTime.parse("2026-04-10T08:30:00Z")
        );
        Page<EmailLog> page = new PageImpl<>(
                List.of(emailLog),
                PageRequest.of(3, 5, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "sentAt")),
                20
        );

        when(emailLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<EmailLog>>any(), any(Pageable.class)))
                .thenReturn(page);

        EmailSearchData result = notificationService.searchEmails(request);

        verify(emailLogRepository).findAll(specificationCaptor.capture(), pageableCaptor.capture());

        CriteriaFixtures fixtures = new CriteriaFixtures();
        Specification<EmailLog> specification = specificationCaptor.getValue();
        assertSpecificationDoesNotThrow(specification, fixtures);

        verify(fixtures.root).get("recipientEmail");
        verify(fixtures.root).get("subject");
        verify(fixtures.root).get("errorMessage");
        verify(fixtures.root).get("status");
        verify(fixtures.root, times(2)).get("createdAt");
        verify(fixtures.root, times(2)).get("sentAt");

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(3);
        assertThat(pageable.getPageSize()).isEqualTo(5);
        assertThat(pageable.getSort()).isEqualTo(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "sentAt"));
        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).id()).isEqualTo(emailLog.getId());
        assertThat(result.items().get(0).emailType()).isEqualTo(EmailType.SYSTEM_ANNOUNCEMENT.name());
        assertThat(result.items().get(0).status()).isEqualTo(EmailStatus.SENT);
        assertThat(result.pagination().page()).isEqualTo(4);
        assertThat(result.pagination().pageSize()).isEqualTo(5);
                assertThat(result.pagination().total()).isEqualTo(20);
                assertThat(result.pagination().totalPages()).isEqualTo(4);
        assertThat(result.pagination().hasNext()).isFalse();
    }

    @Test
    void searchEmails_shouldThrowWhenSortByIsInvalid() {
        EmailSearchRequest request = new EmailSearchRequest(
                null,
                null,
                new RequestPagination(1, 10),
                new Sort("unsupported", "ASC")
        );

        assertThatThrownBy(() -> notificationService.searchEmails(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT));

        verifyNoInteractions(emailLogRepository);
    }

    @Test
    void searchEmails_shouldThrowWhenDateRangeIsInvalid() {
        EmailSearchRequest request = new EmailSearchRequest(
                null,
                new EmailSearchRequest.Filter(
                        null,
                        OffsetDateTime.parse("2026-04-11T08:00:00Z"),
                        OffsetDateTime.parse("2026-04-10T08:00:00Z"),
                        null,
                        null
                ),
                null,
                null
        );

        assertThatThrownBy(() -> notificationService.searchEmails(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_DATE_RANGE));

        verifyNoInteractions(emailLogRepository);
    }

    @Test
    void updateEmail_shouldThrowWhenEmailNotFound() {
        UUID emailId = UUID.randomUUID();
        when(emailLogRepository.findById(emailId)).thenReturn(Optional.empty());
                UpdateEmailRequest request = new UpdateEmailRequest(EmailStatus.SENT, "ok");

                assertThatThrownBy(() -> notificationService.updateEmail(emailId, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_NOT_FOUND));

        verify(emailLogRepository, never()).save(any(EmailLog.class));
    }

    @Test
    void updateEmail_shouldReturnSavedEmailWhenRequestIsNull() {
        UUID emailId = UUID.randomUUID();
        EmailLog emailLog = createEmailLog(
                emailId,
                "member@example.com",
                "System announcement",
                EmailType.SYSTEM_ANNOUNCEMENT,
                EmailStatus.PENDING,
                "old error",
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z"),
                null
        );
        when(emailLogRepository.findById(emailId)).thenReturn(Optional.of(emailLog));
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmailRecord result = notificationService.updateEmail(emailId, null);

        verify(emailLogRepository).save(emailLogCaptor.capture());
        EmailLog saved = emailLogCaptor.getValue();

        assertThat(saved.getStatus()).isEqualTo(EmailStatus.PENDING);
        assertThat(saved.getErrorMessage()).isEqualTo("old error");
        assertThat(saved.getSentAt()).isNull();
        assertThat(result.id()).isEqualTo(emailId);
        assertThat(result.recipientEmail()).isEqualTo("member@example.com");
        assertThat(result.emailType()).isEqualTo(EmailType.SYSTEM_ANNOUNCEMENT.name());
        assertThat(result.status()).isEqualTo(EmailStatus.PENDING);
        assertThat(result.errorMessage()).isEqualTo("old error");
        assertThat(result.sentAt()).isNull();
    }

    @Test
    void updateEmail_shouldSaveNullErrorMessageWhenStatusIsNull() {
        UUID emailId = UUID.randomUUID();
        OffsetDateTime sentAt = OffsetDateTime.parse("2026-04-20T08:30:00Z");
        EmailLog emailLog = createEmailLog(
                emailId,
                "member@example.com",
                "System announcement",
                EmailType.SYSTEM_ANNOUNCEMENT,
                EmailStatus.FAILED,
                "old error",
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z"),
                sentAt
        );
        when(emailLogRepository.findById(emailId)).thenReturn(Optional.of(emailLog));
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmailRecord result = notificationService.updateEmail(emailId, new UpdateEmailRequest(null, null));

        verify(emailLogRepository).save(emailLogCaptor.capture());
        EmailLog saved = emailLogCaptor.getValue();

        assertThat(saved.getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(saved.getErrorMessage()).isNull();
        assertThat(saved.getSentAt()).isEqualTo(sentAt);
        assertThat(result.status()).isEqualTo(EmailStatus.FAILED);
        assertThat(result.errorMessage()).isNull();
        assertThat(result.sentAt()).isEqualTo(sentAt);
    }

    @Test
    void updateEmail_shouldUpdateStatusFailedWithoutSentAtAndKeepShortErrorMessage() {
        UUID emailId = UUID.randomUUID();
        EmailLog emailLog = createEmailLog(
                emailId,
                "member@example.com",
                "System announcement",
                EmailType.SYSTEM_ANNOUNCEMENT,
                EmailStatus.PENDING,
                "old error",
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z"),
                null
        );
        when(emailLogRepository.findById(emailId)).thenReturn(Optional.of(emailLog));
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmailRecord result = notificationService.updateEmail(emailId, new UpdateEmailRequest(EmailStatus.FAILED, "Provider timeout"));

        verify(emailLogRepository).save(emailLogCaptor.capture());
        EmailLog saved = emailLogCaptor.getValue();

        assertThat(saved.getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(saved.getSentAt()).isNull();
        assertThat(saved.getErrorMessage()).isEqualTo("Provider timeout");
        assertThat(result.status()).isEqualTo(EmailStatus.FAILED);
        assertThat(result.sentAt()).isNull();
        assertThat(result.errorMessage()).isEqualTo("Provider timeout");
    }

    @Test
    void updateEmail_shouldKeepExistingSentAtWhenStatusIsSentAndErrorMessageIsShort() {
        UUID emailId = UUID.randomUUID();
        OffsetDateTime sentAt = OffsetDateTime.parse("2026-04-20T08:30:00Z");
        EmailLog emailLog = createEmailLog(
                emailId,
                "member@example.com",
                "System announcement",
                EmailType.SYSTEM_ANNOUNCEMENT,
                EmailStatus.PENDING,
                "old error",
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z"),
                sentAt
        );
        when(emailLogRepository.findById(emailId)).thenReturn(Optional.of(emailLog));
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmailRecord result = notificationService.updateEmail(emailId, new UpdateEmailRequest(EmailStatus.SENT, "Resolved"));

        verify(emailLogRepository).save(emailLogCaptor.capture());
        EmailLog saved = emailLogCaptor.getValue();

        assertThat(saved.getStatus()).isEqualTo(EmailStatus.SENT);
        assertThat(saved.getSentAt()).isEqualTo(sentAt);
        assertThat(saved.getErrorMessage()).isEqualTo("Resolved");
        assertThat(result.status()).isEqualTo(EmailStatus.SENT);
        assertThat(result.sentAt()).isEqualTo(sentAt);
        assertThat(result.errorMessage()).isEqualTo("Resolved");
    }

    @Test
    void updateEmail_shouldSetSentAtAndTrimLongErrorMessageWhenStatusIsSent() {
        UUID emailId = UUID.randomUUID();
        EmailLog emailLog = createEmailLog(
                emailId,
                "member@example.com",
                "System announcement",
                EmailType.SYSTEM_ANNOUNCEMENT,
                EmailStatus.PENDING,
                "old error",
                UUID.randomUUID(),
                OffsetDateTime.parse("2026-04-10T07:30:00Z"),
                null
        );
        String longErrorMessage = "x".repeat(4105);
        when(emailLogRepository.findById(emailId)).thenReturn(Optional.of(emailLog));
        when(emailLogRepository.save(any(EmailLog.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmailRecord result = notificationService.updateEmail(emailId, new UpdateEmailRequest(EmailStatus.SENT, longErrorMessage));

        verify(emailLogRepository).save(emailLogCaptor.capture());
        EmailLog saved = emailLogCaptor.getValue();

        assertThat(saved.getStatus()).isEqualTo(EmailStatus.SENT);
        assertThat(saved.getSentAt()).isNotNull();
        assertThat(saved.getErrorMessage()).hasSize(4000);
        assertThat(saved.getErrorMessage()).isEqualTo(longErrorMessage.substring(0, 4000));
        assertThat(result.status()).isEqualTo(EmailStatus.SENT);
        assertThat(result.sentAt()).isNotNull();
        assertThat(result.errorMessage()).hasSize(4000);
    }

    private static EmailLog createEmailLog(
            UUID id,
            String recipientEmail,
            String subject,
            EmailType emailType,
            EmailStatus status,
            String errorMessage,
            UUID batchId,
            OffsetDateTime createdAt,
            OffsetDateTime sentAt
    ) {
        EmailLog emailLog = new EmailLog();
        emailLog.setId(id);
        emailLog.setRecipientEmail(recipientEmail);
        emailLog.setSubject(subject);
        emailLog.setEmailType(emailType);
        emailLog.setPayload(Map.of("message", subject));
        emailLog.setTemplateId(UUID.randomUUID());
        emailLog.setTemplateSnapshot("<html>" + subject + "</html>");
        emailLog.setTemplateVersion(1);
        emailLog.setStatus(status);
        emailLog.setErrorMessage(errorMessage);
        emailLog.setBatchId(batchId);
        emailLog.setCreatedAt(createdAt);
        emailLog.setSentAt(sentAt);
        return emailLog;
    }

        private void assertSpecificationDoesNotThrow(Specification<EmailLog> specification, CriteriaFixtures fixtures) {
                assertThatCode(() -> specification.toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                                .doesNotThrowAnyException();
        }

    private static final class CriteriaFixtures {
        private final CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        private final CriteriaQuery<EmailLog> query = mockCriteriaQuery();
        private final Root<EmailLog> root = mockRoot();
    }

    @SuppressWarnings("unchecked")
    private static CriteriaQuery<EmailLog> mockCriteriaQuery() {
        return mock(CriteriaQuery.class);
    }

    @SuppressWarnings("unchecked")
    private static Root<EmailLog> mockRoot() {
        return mock(Root.class);
    }
}