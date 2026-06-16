package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.common.utils.PaginationHelper;
import sdc.taskmanagement.common.utils.SortHelper;
import sdc.taskmanagement.common.validation.DateTimeRangeValidator;
import sdc.taskmanagement.dto.email_log.EmailRecord;
import sdc.taskmanagement.dto.email_log.EmailSearchData;
import sdc.taskmanagement.dto.email_log.EmailSearchRequest;
import sdc.taskmanagement.dto.email_log.UpdateEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailResponse;
import sdc.taskmanagement.entity.EmailLog;
import sdc.taskmanagement.enums.EmailErrorCode;
import sdc.taskmanagement.enums.EmailStatus;
import sdc.taskmanagement.repository.EmailLogRepository;
import sdc.taskmanagement.service.EmailApplicationService;
import sdc.taskmanagement.service.NotificationService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation for managing notifications.
 *
 * @version 1.0
 * @author Thanh
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final String CREATED_AT = "createdAt";
    private static final Set<String> ALLOWED_SORT_BY = Set.of(CREATED_AT, "sentAt", "recipientEmail", "emailType", "status");

    private final EmailApplicationService emailApplicationService;
    private final EmailLogRepository emailLogRepository;

    /**
     * <PRE>
     * 1.Function name:
     *    sendEmail
     *
     * 2.The outline:
     *         Process incoming email send requests.
     *
     * 3.Function explanation:
     *         Generates a batch ID and delegating to the EmailApplicationService.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request SendEmailRequest DTO containing payload, recipients and type
     * @return SendEmailResponse result containing queued count and batch ID
     */
    @Override
    public SendEmailResponse sendEmail(SendEmailRequest request) {
        log.info("Processing notification request for email type: {}", request.emailType());

        // Validate synchronously first so schema errors surface as HTTP 400 via GlobalExceptionHandler,
        // not as unhandled exceptions inside the @Async method.
        emailApplicationService.validateEmailsRequest(request);

        UUID batchId = UUID.randomUUID();
        emailApplicationService.processEmails(request, batchId);

        return new SendEmailResponse(request.recipients().size(), batchId);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    searchEmails
     *
     * 2.The outline:
     *         Search email logs with filter, pagination, and sorting.
     *
     * 3.Function explanation:
     *         Normalize request defaults, validate date ranges, query repository by specification, and map results.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request email search request
     * @return email search result data
     */
    @Override
    public EmailSearchData searchEmails(EmailSearchRequest request) {
        EmailSearchRequest requestValue = request == null
                ? new EmailSearchRequest(null, null, null, null)
                : request;

        validateDateRange(requestValue);
        int page = PaginationHelper.resolvePage(requestValue.pagination(), DEFAULT_PAGE, EmailErrorCode.EMAIL_INVALID_INPUT);
        int pageSize = PaginationHelper.resolvePageSize(requestValue.pagination(), DEFAULT_PAGE_SIZE, EmailErrorCode.EMAIL_INVALID_INPUT);
        Sort sort = buildSort(requestValue);
        Pageable pageable = PageRequest.of(page - 1, pageSize, sort);

        Page<EmailLog> emailLogPage = emailLogRepository.findAll(buildSpecification(requestValue), pageable);
        List<EmailRecord> records = emailLogPage.getContent().stream().map(this::mapEmailRecord).toList();
        ResponsePagination pagination = PaginationHelper.buildResponsePagination(page, pageSize, emailLogPage);

        return new EmailSearchData(records, pagination);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    updateEmail
     *
     * 2.The outline:
     *         Update email log status and error details.
     *
     * 3.Function explanation:
     *         Resolve existing email log, apply requested fields, persist changes, and map updated response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param emailId email log id
     * @param request update email request
     * @return updated email record
     * @exception BusinessException when email log is not found
     */
    @Override
    public EmailRecord updateEmail(UUID emailId, UpdateEmailRequest request) {
        EmailLog emailLog = emailLogRepository.findById(emailId)
                .orElseThrow(() -> new BusinessException(EmailErrorCode.EMAIL_NOT_FOUND));

        if (request != null && request.status() != null) {
            emailLog.setStatus(request.status());
            if (request.status() == EmailStatus.SENT && emailLog.getSentAt() == null) {
                emailLog.setSentAt(OffsetDateTime.now());
            }
        }
        if (request != null) {
            emailLog.setErrorMessage(trimErrorMessage(request.errorMessage()));
        }

        EmailLog saved = emailLogRepository.save(emailLog);
        return mapEmailRecord(saved);
    }

    private void validateDateRange(EmailSearchRequest request) {
        if (request.filter() == null) {
            return;
        }
        DateTimeRangeValidator.validateRange(
                request.filter().createdFrom(),
                request.filter().createdTo(),
                EmailErrorCode.EMAIL_INVALID_DATE_RANGE
        );
        DateTimeRangeValidator.validateRange(
                request.filter().sentFrom(),
                request.filter().sentTo(),
                EmailErrorCode.EMAIL_INVALID_DATE_RANGE
        );
    }

    private Sort buildSort(EmailSearchRequest request) {
        if (request.sort() == null || !StringUtils.hasText(request.sort().sortBy())) {
            return Sort.by(Sort.Direction.DESC, CREATED_AT);
        }

        String sortBy = request.sort().sortBy();
        if (!ALLOWED_SORT_BY.contains(sortBy)) {
            throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        Sort.Direction direction = SortHelper.resolveDirection(
                request.sort().sortOrder(),
                Sort.Direction.DESC,
                EmailErrorCode.EMAIL_INVALID_INPUT
        );
        return Sort.by(direction, sortBy);
    }

    private Specification<EmailLog> buildSpecification(EmailSearchRequest request) {
        Specification<EmailLog> specification = Specification.where(null);

        if (StringUtils.hasText(request.keywords())) {
            String keyword = "%" + request.keywords().trim().toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, q, builder) -> builder.or(
                    builder.like(builder.lower(root.get("recipientEmail")), keyword),
                    builder.like(builder.lower(root.get("subject")), keyword),
                    builder.like(builder.lower(root.get("errorMessage")), keyword)
            ));
        }

        if (request.filter() != null && request.filter().status() != null) {
            specification = specification.and((root, q, builder) -> builder.equal(root.get("status"), request.filter().status()));
        }

        if (request.filter() != null) {
            specification = addDateRange(specification, CREATED_AT, request.filter().createdFrom(), request.filter().createdTo());
            specification = addDateRange(specification, "sentAt", request.filter().sentFrom(), request.filter().sentTo());
        }

        return specification;
    }

    private Specification<EmailLog> addDateRange(
            Specification<EmailLog> specification,
            String field,
            OffsetDateTime from,
            OffsetDateTime to
    ) {
        if (from != null) {
            specification = specification.and((root, q, builder) -> builder.greaterThanOrEqualTo(root.get(field), from));
        }
        if (to != null) {
            specification = specification.and((root, q, builder) -> builder.lessThanOrEqualTo(root.get(field), to));
        }
        return specification;
    }

    private EmailRecord mapEmailRecord(EmailLog emailLog) {
        return new EmailRecord(
                emailLog.getId(),
                emailLog.getRecipientEmail(),
                emailLog.getSubject(),
                emailLog.getEmailType() != null ? emailLog.getEmailType().name() : null,
                emailLog.getPayload(),
                emailLog.getTemplateId(),
                emailLog.getTemplateSnapshot(),
                emailLog.getTemplateVersion(),
                emailLog.getStatus(),
                emailLog.getErrorMessage(),
                emailLog.getBatchId(),
                emailLog.getCreatedAt(),
                emailLog.getSentAt()
        );
    }

    private String trimErrorMessage(String message) {
        if (message == null) {
            return null;
        }
        return message.length() > 4000 ? message.substring(0, 4000) : message;
    }
}
