package sdc.taskmanagement.service;

import org.springframework.stereotype.Service;

import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.entity.EmailLog;

import java.util.UUID;

/**
 * Service for coordinating email delivery flow.
 *
 * @version 1.0
 * @author Thanh
 */
@Service
public interface EmailApplicationService {

    /**
     * <PRE>
     * 1.Function name:
     *    validateEmailsRequest
     *
     * 2.The outline:
     *         Synchronously validate the email request payload against the email-type-specific schema.
     *
     * 3.Function explanation:
     *         Resolve email definition by type and run schema validation on the inner payload.
     *         Throws BusinessException on failure so GlobalExceptionHandler can return HTTP 400.
     *
     * 4.Remark:
     *         Must be called before processEmails to ensure validation errors surface as HTTP 4xx,
     *         not as unhandled async exceptions.
     *
     * </PRE>
     * @param request generic email content
     * @exception BusinessException when payload fails schema validation
     */
    void validateEmailsRequest(SendEmailRequest request);

    /**
     * <PRE>
     * 1.Function name:
     *    processEmails
     *
     * 2.The outline:
     *         Coordinate rendering and sending emails.
     *
     * 3.Function explanation:
     *         Orchestrate handlers, template renderer, and integration client.
     *
     * 4.Remark:
     *         This method runs asynchronously. Call validateEmailsRequest first.
     *
     * </PRE>
     * @param request generic email content
     * @param batchId UUID tracing
     */
    void processEmails(SendEmailRequest request, UUID batchId);

    /**
     * <PRE>
     * 1.Function name:
     *    sendAsync
     *
     * 2.The outline:
     *         Send one email log asynchronously using the shared log-backed flow.
     *
     * 3.Function explanation:
     *         Dispatch one stored email log through the provider client on the configured executor.
     *
     * 4.Remark:
     *         Used by retry processing and any future log-backed dispatch flow.
     *
     * </PRE>
     * @param log email log to send
     */
    void sendAsync(EmailLog log);

    /**
     * <PRE>
     * 1.Function name:
     *    sendFromLog
     *
     * 2.The outline:
     *         Send one email using the persisted snapshot data.
     *
     * 3.Function explanation:
     *         Reuse the stored subject and template snapshot without re-rendering the template.
     *
     * 4.Remark:
     *         This method owns the final status transition and retry scheduling fields.
     *
     * </PRE>
     * @param log email log to process
     */
    void sendFromLog(EmailLog log);
}
