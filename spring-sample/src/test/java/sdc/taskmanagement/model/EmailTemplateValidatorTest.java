package sdc.taskmanagement.model;

import org.junit.jupiter.api.Test;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;
import sdc.taskmanagement.enums.EmailErrorCode;
import sdc.taskmanagement.enums.EmailType;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

class EmailTemplateValidatorTest {

    private final EmailTemplateValidator emailTemplateValidator = new EmailTemplateValidator();

    @Test
    void validateSearchRequest_shouldAllowNullRequest() {
        emailTemplateValidator.validateSearchRequest(null);
    }

    @Test
    void validateSearchRequest_shouldThrowWhenVersionIsInvalid() {
        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                null,
                new EmailTemplateSearchRequest.Filter(
                        EmailType.REGISTRATION,
                        true,
                        0,
                        null,
                        null,
                        null,
                        null
                ),
                null,
                null
        );

        assertThatThrownBy(() -> emailTemplateValidator.validateSearchRequest(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT));
    }

    @Test
    void validateSearchRequest_shouldThrowWhenCreatedDateRangeIsInvalid() {
        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                null,
                new EmailTemplateSearchRequest.Filter(
                        EmailType.REGISTRATION,
                        true,
                        1,
                        OffsetDateTime.parse("2026-04-22T10:00:00Z"),
                        OffsetDateTime.parse("2026-04-21T10:00:00Z"),
                        null,
                        null
                ),
                null,
                null
        );

        assertThatThrownBy(() -> emailTemplateValidator.validateSearchRequest(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_DATE_RANGE));
    }

    @Test
    void validateSearchRequest_shouldThrowWhenUpdatedDateRangeIsInvalid() {
        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                null,
                new EmailTemplateSearchRequest.Filter(
                        EmailType.REGISTRATION,
                        true,
                        1,
                        null,
                        null,
                        OffsetDateTime.parse("2026-04-22T10:00:00Z"),
                        OffsetDateTime.parse("2026-04-21T10:00:00Z")
                ),
                null,
                null
        );

        assertThatThrownBy(() -> emailTemplateValidator.validateSearchRequest(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_DATE_RANGE));
    }
}