package tma.sample.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.web.bind.MethodArgumentNotValidException;
import tma.sample.common.validation.JsonSchemaValidator;
import tma.sample.dto.project.ProjectSearchRequest;
import tma.sample.service.project.impl.ProjectSearchRequestSchemaValidator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectSearchRequestSchemaValidatorTest {

    private final ProjectSearchRequestSchemaValidator validator = new ProjectSearchRequestSchemaValidator(
            new JsonSchemaValidator(new DefaultResourceLoader(), new ObjectMapper())
    );

    @Test
    void validate_shouldPassForEmptyRequestBody() {
        ProjectSearchRequest request = new ProjectSearchRequest();

        assertThatCode(() -> validator.validate(request)).doesNotThrowAnyException();
    }

    @Test
    void validate_shouldPassForValidRequest() {
        ProjectSearchRequest request = new ProjectSearchRequest();
        request.setPagination(new ProjectSearchRequest.Pagination(1, 10));
        request.setSort(new ProjectSearchRequest.Sort("createdAt", "DESC"));

        assertThatCode(() -> validator.validate(request)).doesNotThrowAnyException();
    }

    @Test
    void validate_shouldThrowMethodArgumentNotValidExceptionForInvalidRequest() {
        ProjectSearchRequest request = new ProjectSearchRequest();
        request.setPagination(new ProjectSearchRequest.Pagination(0, 10));

        assertThatThrownBy(() -> validator.validate(request))
                .isInstanceOf(MethodArgumentNotValidException.class)
                .satisfies(ex -> {
                    MethodArgumentNotValidException validationException = (MethodArgumentNotValidException) ex;
                    assertThat(validationException.getBindingResult().getFieldErrors()).isNotEmpty();
                    assertThat(validationException.getBindingResult().getFieldErrors().get(0).getField())
                            .isEqualTo("pagination.page");
                });
    }
}
