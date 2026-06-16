package sdc.taskmanagement.common.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.project.ProjectSearchRequest;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.model.ProjectValidator;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class ProjectValidatorTest {

    private final ProjectValidator projectValidator = new ProjectValidator();

    @Test
    void validateSearchRequest_shouldReturnWhenRequestIsNull() {
        assertThatCode(() -> projectValidator.validateSearchRequest(null))
                .doesNotThrowAnyException();
    }

    @Test
    void validateSearchRequest_shouldReturnWhenFilterIsNull() {
        ProjectSearchRequest request = new ProjectSearchRequest(null, null, null, null);

        assertThatCode(() -> projectValidator.validateSearchRequest(request))
                .doesNotThrowAnyException();
    }

    @Test
    void validateSearchRequest_shouldReturnWhenDateRangeIsValid() {
        OffsetDateTime createdFrom = OffsetDateTime.parse("2026-04-09T08:00:00Z");
        OffsetDateTime createdTo = OffsetDateTime.parse("2026-04-10T08:00:00Z");
        ProjectSearchRequest request = new ProjectSearchRequest(
                null,
                new ProjectSearchRequest.Filter(null, createdFrom, createdTo),
                null,
                null
        );

        assertThatCode(() -> projectValidator.validateSearchRequest(request))
                .doesNotThrowAnyException();
    }

    @Test
    void validateSearchRequest_shouldThrowBusinessExceptionWhenDateRangeIsInvalid() {
        OffsetDateTime createdFrom = OffsetDateTime.parse("2026-04-10T08:00:00Z");
        OffsetDateTime createdTo = OffsetDateTime.parse("2026-04-09T08:00:00Z");
        ProjectSearchRequest request = new ProjectSearchRequest(
                null,
                new ProjectSearchRequest.Filter(null, createdFrom, createdTo),
                null,
                null
        );

        assertThatThrownBy(() -> projectValidator.validateSearchRequest(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ProjectErrorCode.PROJECT_INVALID_DATE_RANGE));
    }
}
