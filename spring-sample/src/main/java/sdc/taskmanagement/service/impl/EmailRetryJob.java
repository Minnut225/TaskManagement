package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;
import sdc.taskmanagement.entity.EmailLog;
import sdc.taskmanagement.enums.CommonErrorCode;
import sdc.taskmanagement.enums.EmailStatus;
import sdc.taskmanagement.repository.EmailLogRepository;
import sdc.taskmanagement.service.EmailApplicationService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Scheduled retry processor for failed email logs.
 * @version 1.0
 * @author Thanh
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class EmailRetryJob {

    private static final int RETRY_BATCH_SIZE = 50;
    private static final Duration RETRY_RESERVATION_WINDOW = Duration.ofMinutes(5);

    private final EmailLogRepository emailLogRepository;
    private final EmailApplicationService emailApplicationService;

    /**
     * <PRE>
     * 1.Function name:
     *    processRetryEmails
     *
     * 2.The outline:
     *         Pick due failed email logs and queue retry dispatch.
     *
     * 3.Function explanation:
     *         - Load a bounded batch of due failed logs.
     *         - Reserve a short retry window to avoid duplicate selection.
     *         - Dispatch each log through the async email service.
     *
     * 4.Remark:
     *         The scheduler itself stays lightweight and does not block on SendGrid calls.
     *
     * </PRE>
     */
    @Scheduled(cron = "*/10 * * * * *")
    public void processRetryEmails() {
        OffsetDateTime now = OffsetDateTime.now();
        Page<EmailLog> retryPage = emailLogRepository.findByStatusAndNextRetryAtLessThanEqual(
                EmailStatus.FAILED,
                now,
                PageRequest.of(0, RETRY_BATCH_SIZE, Sort.by(Sort.Direction.ASC, "nextRetryAt").and(Sort.by(Sort.Direction.ASC, "createdAt")))
        );

        List<EmailLog> retryLogs = retryPage.getContent();
        if (retryLogs.isEmpty()) {
            return;
        }

        reserveRetryWindow(retryLogs, now);

        for (EmailLog emailLog : retryLogs) {
            emailApplicationService.sendAsync(emailLog);
        }

        log.info("Queued {} email retries for dispatch", retryLogs.size());
    }

    /**
     * <PRE>
     * 1.Function name:
     *    reserveRetryWindow
     *
     * 2.The outline:
     *         Move selected retry logs out of immediate eligibility.
     *
     * 3.Function explanation:
     *         - Mark the last attempt timestamp at claim time.
     *         - Push nextRetryAt into a short reservation window.
     *         - Persist the claimed batch before async dispatch begins.
     *
     * 4.Remark:
     *         This keeps a single-instance scheduler from re-picking the same batch.
     *
     * </PRE>
     * @param retryLogs claimed retry logs
     * @param now current timestamp
     * @exception BusinessException when the reservation update cannot be saved
     */
    private void reserveRetryWindow(List<EmailLog> retryLogs, OffsetDateTime now) {
        OffsetDateTime reservedAt = now.plus(RETRY_RESERVATION_WINDOW);
        for (EmailLog emailLog : retryLogs) {
            emailLog.setLastAttemptAt(now);
            emailLog.setNextRetryAt(reservedAt);
        }

        try {
            emailLogRepository.saveAll(retryLogs);
        } catch (RuntimeException ex) {
            ExceptionLogHelper.errorRootCause(
                    log,
                    ex,
                    "Failed to reserve retry batch size=" + retryLogs.size()
            );
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR, ex);
        }
    }
}