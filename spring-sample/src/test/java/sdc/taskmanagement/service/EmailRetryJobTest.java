package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.entity.EmailLog;
import sdc.taskmanagement.enums.EmailStatus;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.repository.EmailLogRepository;
import sdc.taskmanagement.service.impl.EmailRetryJob;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailRetryJobTest {

    @Mock
    private EmailLogRepository emailLogRepository;

    @Mock
    private EmailApplicationService emailApplicationService;

    @InjectMocks
    private EmailRetryJob emailRetryJob;

    @Test
    void processRetryEmails_shouldReserveBatchAndDispatchEachLog() {
        EmailLog firstLog = createEmailLog("first@example.com");
        EmailLog secondLog = createEmailLog("second@example.com");
        Page<EmailLog> retryPage = new PageImpl<>(List.of(firstLog, secondLog), PageRequest.of(0, 50), 2);

        when(emailLogRepository.findByStatusAndNextRetryAtLessThanEqual(eq(EmailStatus.FAILED), any(), any(Pageable.class)))
                .thenReturn(retryPage);
        when(emailLogRepository.saveAll(any(Iterable.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OffsetDateTime before = OffsetDateTime.now();
        emailRetryJob.processRetryEmails();

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(emailLogRepository).saveAll(captor.capture());
        List<EmailLog> reservedLogs = captor.getValue();

        assertThat(reservedLogs).hasSize(2);
        assertThat(reservedLogs.get(0).getLastAttemptAt()).isNotNull();
        assertThat(reservedLogs.get(0).getNextRetryAt()).isAfter(before.plusMinutes(4));
        assertThat(reservedLogs.get(1).getLastAttemptAt()).isNotNull();
        assertThat(reservedLogs.get(1).getNextRetryAt()).isAfter(before.plusMinutes(4));

        verify(emailApplicationService).sendAsync(firstLog);
        verify(emailApplicationService).sendAsync(secondLog);
    }

    @Test
    void processRetryEmails_shouldReturnWhenNoDueEmails() {
        Page<EmailLog> retryPage = new PageImpl<>(List.of(), PageRequest.of(0, 50), 0);

        when(emailLogRepository.findByStatusAndNextRetryAtLessThanEqual(eq(EmailStatus.FAILED), any(), any(Pageable.class)))
                .thenReturn(retryPage);

        emailRetryJob.processRetryEmails();

        verify(emailLogRepository, never()).saveAll(any(Iterable.class));
        verifyNoInteractions(emailApplicationService);
    }

    @Test
    void processRetryEmails_shouldThrowBusinessExceptionWhenReservationCannotBeSaved() {
        EmailLog retryLog = createEmailLog("failed@example.com");
        Page<EmailLog> retryPage = new PageImpl<>(List.of(retryLog), PageRequest.of(0, 50), 1);

        when(emailLogRepository.findByStatusAndNextRetryAtLessThanEqual(eq(EmailStatus.FAILED), any(), any(Pageable.class)))
                .thenReturn(retryPage);
        when(emailLogRepository.saveAll(any(Iterable.class))).thenThrow(new RuntimeException("database unavailable"));

        assertThrows(BusinessException.class, () -> emailRetryJob.processRetryEmails());

        verify(emailLogRepository).saveAll(any(Iterable.class));
        verifyNoInteractions(emailApplicationService);
    }

    private static EmailLog createEmailLog(String recipientEmail) {
        EmailLog emailLog = new EmailLog();
        emailLog.setId(UUID.randomUUID());
        emailLog.setRecipientEmail(recipientEmail);
        emailLog.setEmailType(EmailType.SYSTEM_ANNOUNCEMENT);
        emailLog.setSubject("System announcement");
        emailLog.setTemplateSnapshot("<html>announcement</html>");
        emailLog.setTemplateVersion(1);
        emailLog.setStatus(EmailStatus.FAILED);
        emailLog.setRetryCount(1);
        emailLog.setMaxRetry(3);
        emailLog.setCreatedAt(OffsetDateTime.now().minusMinutes(10));
        emailLog.setBatchId(UUID.randomUUID());
        return emailLog;
    }
}