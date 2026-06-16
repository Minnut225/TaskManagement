package sdc.taskmanagement.common.validation;

import org.junit.jupiter.api.Test;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.ProjectErrorCode;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DateTimeRangeValidatorTest {

    @Test
    void validateRange_shouldPassWhenBoundariesAreNull() {
        assertThatCode(() -> DateTimeRangeValidator.validateRange(null, null, ProjectErrorCode.PROJECT_INVALID_DATE_RANGE))
                .doesNotThrowAnyException();
    }

    @Test
    void validateRange_shouldPassWhenToIsNull() {
        OffsetDateTime from = OffsetDateTime.parse("2026-04-09T08:00:00Z");

        assertThatCode(() -> DateTimeRangeValidator.validateRange(from, null, ProjectErrorCode.PROJECT_INVALID_DATE_RANGE))
                .doesNotThrowAnyException();
    }

    @Test
    void validateRange_shouldPassWhenFromEqualsTo() {
        OffsetDateTime value = OffsetDateTime.parse("2026-04-09T08:00:00Z");

        assertThatCode(() -> DateTimeRangeValidator.validateRange(value, value, ProjectErrorCode.PROJECT_INVALID_DATE_RANGE))
                .doesNotThrowAnyException();
    }

    @Test
    void validateRange_shouldThrowWhenFromAfterTo() {
        OffsetDateTime from = OffsetDateTime.parse("2026-04-10T08:00:00Z");
        OffsetDateTime to = OffsetDateTime.parse("2026-04-09T08:00:00Z");

        assertThatThrownBy(() -> DateTimeRangeValidator.validateRange(from, to, ProjectErrorCode.PROJECT_INVALID_DATE_RANGE))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ProjectErrorCode.PROJECT_INVALID_DATE_RANGE));
    }
}

