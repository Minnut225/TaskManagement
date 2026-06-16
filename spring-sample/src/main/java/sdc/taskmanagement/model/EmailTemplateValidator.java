package sdc.taskmanagement.model;

import org.springframework.stereotype.Component;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.validation.DateTimeRangeValidator;
import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;
import sdc.taskmanagement.enums.EmailErrorCode;

/**
 * Validator for email template search request payloads and related filter rules.
 * @version 1.0
 * @author Thanh
 */
@Component
public class EmailTemplateValidator {

    /**
     * <PRE>
     * 1.Function name:
     *    validateSearchRequest
     *
     * 2.The outline:
     *         Validate email template search request payload.
     *
     * 3.Function explanation:
     *         - Skip validation when request or filter is missing.
     *         - Validate template version when provided.
     *         - Validate createdAt and updatedAt date ranges.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request search request
     * @exception BusinessException when the request contains invalid business constraints
     */
    public void validateSearchRequest(EmailTemplateSearchRequest request) {
        if (request == null || request.filter() == null) {
            return;
        }

        if (request.filter().version() != null && request.filter().version() < 1) {
            throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        DateTimeRangeValidator.validateRange(
                request.filter().createdFrom(),
                request.filter().createdTo(),
                EmailErrorCode.EMAIL_INVALID_DATE_RANGE
        );
        DateTimeRangeValidator.validateRange(
                request.filter().updatedFrom(),
                request.filter().updatedTo(),
                EmailErrorCode.EMAIL_INVALID_DATE_RANGE
        );
    }
}