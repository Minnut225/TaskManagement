package sdc.taskmanagement.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.aop.EmailDispatchTrace;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;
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
import sdc.taskmanagement.model.*;
import sdc.taskmanagement.repository.EmailLogRepository;
import sdc.taskmanagement.service.EmailApplicationService;
import sdc.taskmanagement.service.EmailTemplateService;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Application service orchestrating email notification send flow.
 *
 * @version 1.0
 * @author Thanh
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailApplicationServiceImpl implements EmailApplicationService {

	private final EmailSchemaValidator emailSchemaValidator;
	private final EmailTemplateService emailTemplateService;
	private final EmailTemplateCacheProperties emailTemplateCacheProperties;
	private final sdc.taskmanagement.service.EmailRenderer emailRenderer;
	private final SendGridClient sendGridClient;
	private final EmailLogRepository emailLogRepository;
	private final ObjectMapper objectMapper;

	/**
	 * <PRE>
	 * 1.Function name:
	 *    processEmails
	 *
	 * 2.The outline:
	 *         Validate payload, render template, send email, and persist logs asynchronously.
	 *
	 * 3.Function explanation:
	 *         Resolve email metadata by type, validate payload schema, map typed data, render content, then send to all recipients.
	 *
	 * 4.Remark:
	 *         None
	 *
	 * </PRE>
	 * @param request generic email content
	 * @param batchId UUID tracing
	 * @exception BusinessException when request is invalid
	 */
	@Override
	public void validateEmailsRequest(SendEmailRequest request) {
		validateRequest(request);
		EmailDefinition emailDefinition = resolveEmailDefinition(request.emailType());
		emailSchemaValidator.validate(emailDefinition.schemaPath(), request.payload());
	}

	@Override
	@Async("emailTaskExecutor")
	@EmailDispatchTrace
	public void processEmails(SendEmailRequest request, UUID batchId) {
		validateRequest(request);
		EmailDefinition emailDefinition = resolveEmailDefinition(request.emailType());
		emailSchemaValidator.validate(emailDefinition.schemaPath(), request.payload());

		EmailData emailData = buildEmailData(request.payload(), emailDefinition.dataClass());
		Map<String, Object> variables = objectMapper.convertValue(emailData, new TypeReference<>() {
        });

		EmailTemplateRenderResult renderResult = resolveTemplateRenderResult(
				request.emailType(),
				emailDefinition.templateName(),
				variables
		);

		for (String recipient : request.recipients()) {
			EmailLog emailLog = buildBaseLog(recipient, request, batchId, renderResult);
			EmailLog persistedLog = persistEmailLog(emailLog);
			sendFromLog(persistedLog);
		}
	}

	/**
	 * <PRE>
	 * 1.Function name:
	 *    resolveTemplateRenderResult
	 *
	 * 2.The outline:
	 *         Resolve the rendered template using either the legacy or cache-backed flow.
	 *
	 * 3.Function explanation:
	 *         - Use the legacy DB plus resource render path when cache mode is disabled.
	 *         - Use the cache-backed template loader and inline renderer when cache mode is enabled.
	 *
	 * 4.Remark:
	 *         The caller keeps the rest of the send flow unchanged.
	 *
	 * </PRE>
	 * @param emailType email type
	 * @param templateName template name
	 * @param variables render variables
	 * @return resolved template render result
	 */
	private EmailTemplateRenderResult resolveTemplateRenderResult(EmailType emailType, String templateName, Map<String, Object> variables) {
		if (!emailTemplateCacheProperties.isUseCache()) {
			return emailTemplateService.resolveAndRender(emailType, templateName, variables);
		}

		EmailTemplate template = emailTemplateService.getTemplateWithCache(emailType.name());
		String renderedContent = emailRenderer.renderInlineTemplate(template.getContent(), variables);
		return new EmailTemplateRenderResult(
				template.getTemplateId(),
				template.getSubject(),
				renderedContent,
				template.getVersion()
		);
	}

	/**
	 * <PRE>
	 * 1.Function name:
	 *    sendAsync
	 *
	 * 2.The outline:
	 *         Send one persisted email log asynchronously.
	 *
	 * 3.Function explanation:
	 *         Delegate the stored log to the shared send flow on the configured executor.
	 *
	 * 4.Remark:
	 *         Used by retry cronjob dispatch.
	 *
	 * </PRE>
	 * @param emailLog persisted email log
	 */
	@Override
	@Async("emailTaskExecutor")
	@EmailDispatchTrace
	public void sendAsync(EmailLog emailLog) {
		sendFromLog(emailLog);
	}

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
	 *         This method updates status and retry metadata in the same log record.
	 *
	 * </PRE>
	 * @param emailLog email log to process
	 */
	@Override
	public void sendFromLog(EmailLog emailLog) {
		validateEmailLog(emailLog);

		OffsetDateTime attemptAt = OffsetDateTime.now();
		emailLog.setLastAttemptAt(attemptAt);

		try {
			sendGridClient.send(emailLog.getRecipientEmail(), emailLog.getSubject(), emailLog.getTemplateSnapshot());
			markSendSuccess(emailLog, attemptAt);
			persistEmailLog(emailLog);
			log.info("Email sent successfully: emailLogId={}, emailType={}, recipient={}", emailLog.getId(), emailLog.getEmailType(), emailLog.getRecipientEmail());
		} catch (RuntimeException ex) {
			markSendFailure(emailLog, ex, attemptAt);
			persistEmailLog(emailLog);
			ExceptionLogHelper.warnRootCause(
					log,
					ex,
					"Failed to send notification email from log id=" + emailLog.getId() + ", emailType=" + emailLog.getEmailType() + ", recipient=" + emailLog.getRecipientEmail()
			);
		}
	}

	private void validateRequest(SendEmailRequest request) {
		if (request == null
				|| request.emailType() == null
				|| request.payload() == null
				|| CollectionUtils.isEmpty(request.recipients())) {
			throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
		}

		boolean invalidRecipient = request.recipients().stream().anyMatch(recipient -> !StringUtils.hasText(recipient));
		if (invalidRecipient) {
			throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
		}
	}

	private EmailDefinition resolveEmailDefinition(EmailType emailType) {
		if (emailType == null) {
			throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
		}

		return switch (emailType) {
			case PROJECT_INVITE -> new EmailDefinition(
					"schemas/email/add-member-to-project-email-data.schema.json",
					"project-invite",
					AddMemberToProjectEmailData.class
			);
			case SYSTEM_ANNOUNCEMENT -> new EmailDefinition(
					"schemas/email/system-announcement-email-data.schema.json",
					"system-announcement",
					SystemAnnouncementEmailData.class
			);
			case REGISTRATION -> new EmailDefinition(
					"schemas/email/registration-email-data.schema.json",
					"registration",
					RegistrationEmailData.class
			);
			case TASK_STATUS_UPDATE -> new EmailDefinition(
					"schemas/email/update-task-status-email-data.schema.json",
					"update-task-status",
					UpdateTaskStatusEmailData.class
			);
			case TASK_ASSIGNMENT -> new EmailDefinition(
					"schemas/email/task-assignment-email-data.schema.json",
					"task-assignment",
					TaskAssignmentEmailData.class
			);
		};
	}

	private <T extends EmailData> T buildEmailData(Map<String, Object> payload, Class<T> dataClass) {
		try {
			return objectMapper.convertValue(payload, dataClass);
		} catch (IllegalArgumentException ex) {
			throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT, ex);
		}
	}

	private EmailLog persistEmailLog(EmailLog emailLog) {
		try {
			return emailLogRepository.save(emailLog);
		} catch (RuntimeException ex) {
			ExceptionLogHelper.errorRootCause(
					log,
					ex,
					"Failed to persist email log id=" + emailLog.getId() + ", emailType=" + emailLog.getEmailType() + ", recipient=" + emailLog.getRecipientEmail()
			);
			throw new BusinessException(CommonErrorCode.INTERNAL_ERROR, ex);
		}
	}

	private void validateEmailLog(EmailLog emailLog) {
		if (emailLog == null
				|| !StringUtils.hasText(emailLog.getRecipientEmail())
				|| !StringUtils.hasText(emailLog.getSubject())
				|| !StringUtils.hasText(emailLog.getTemplateSnapshot())) {
			throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
		}
	}

	private void markSendSuccess(EmailLog emailLog, OffsetDateTime attemptAt) {
		emailLog.setStatus(EmailStatus.SENT);
		emailLog.setSentAt(attemptAt);
		emailLog.setErrorMessage(null);
		emailLog.setNextRetryAt(null);
	}

	private void markSendFailure(EmailLog emailLog, RuntimeException ex, OffsetDateTime attemptAt) {
		int retryCount = emailLog.getRetryCount() == null ? 0 : emailLog.getRetryCount();
		int maxRetry = emailLog.getMaxRetry() == null ? 3 : emailLog.getMaxRetry();

		if (retryCount <= 0) {
			retryCount = 1;
			emailLog.setStatus(EmailStatus.FAILED);
			emailLog.setNextRetryAt(attemptAt.plusMinutes(1));
		} else {
			retryCount++;
			if (retryCount >= maxRetry) {
				emailLog.setStatus(EmailStatus.DEAD);
				emailLog.setNextRetryAt(null);
			} else {
				emailLog.setStatus(EmailStatus.FAILED);
				emailLog.setNextRetryAt(attemptAt.plusSeconds(60L * (1L << retryCount)));
			}
		}

		emailLog.setRetryCount(retryCount);
		emailLog.setErrorMessage(trimErrorMessage(ex.getMessage()));
	}

	/**
	 * <PRE>
	 * 1.Function name:
	 *    buildBaseLog
	 *
	 * 2.The outline:
	 *         Build base email log before sending.
	 *
	 * 3.Function explanation:
	 *         Populate request payload, template snapshot, type, batch id, and pending status.
	 *
	 * 4.Remark:
	 *         None
	 *
	 * </PRE>
	 * @param recipient recipient email
	 * @param request request payload
	 * @param batchId batch id
	 * @param renderResult rendered result
	 * @return initialized email log entity
	 */
	private EmailLog buildBaseLog(
			String recipient,
			SendEmailRequest request,
			UUID batchId,
			EmailTemplateRenderResult renderResult
	) {
		EmailLog emailLog = new EmailLog();
		emailLog.setRecipientEmail(recipient);
		emailLog.setEmailType(request.emailType());
		emailLog.setSubject(renderResult.subject());
		emailLog.setPayload(request.payload());
		emailLog.setTemplateId(renderResult.templateId());
		emailLog.setTemplateSnapshot(renderResult.renderedContent());
		emailLog.setTemplateVersion(renderResult.templateVersion());
		emailLog.setBatchId(batchId);
		emailLog.setStatus(EmailStatus.PENDING);
		emailLog.setRetryCount(0);
		emailLog.setMaxRetry(3);
		emailLog.setCreatedAt(OffsetDateTime.now());
		return emailLog;
	}

	/**
	 * <PRE>
	 * 1.Function name:
	 *    trimErrorMessage
	 *
	 * 2.The outline:
	 *         Limit provider error message length.
	 *
	 * 3.Function explanation:
	 *         Return null for empty message and truncate long text to database-safe size.
	 *
	 * 4.Remark:
	 *         None
	 *
	 * </PRE>
	 * @param message source message
	 * @return normalized message
	 */
	private String trimErrorMessage(String message) {
		if (!StringUtils.hasText(message)) {
			return null;
		}
		return message.length() > 4000 ? message.substring(0, 4000) : message;
	}

	private record EmailDefinition(String schemaPath, String templateName, Class<? extends EmailData> dataClass) {
	}
}
