package sdc.taskmanagement.common.exception;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorResponseTest {

    @Test
    void constructor_shouldCreateEmptyObject() {
        ErrorResponse response = new ErrorResponse();

        assertThat(response.getCode()).isNull();
        assertThat(response.getMessage()).isNull();
        assertThat(response.getErrors()).isNull();
        assertThat(response.getTimestamp()).isNull();
        assertThat(response.getPath()).isNull();
    }

    @Test
    void setAndGetCode() {
        ErrorResponse response = new ErrorResponse();
        response.setCode("TEST_400_ERROR");

        assertThat(response.getCode()).isEqualTo("TEST_400_ERROR");
    }

    @Test
    void setAndGetMessage() {
        ErrorResponse response = new ErrorResponse();
        response.setMessage("Test message");

        assertThat(response.getMessage()).isEqualTo("Test message");
    }

    @Test
    void setAndGetErrors() {
        ErrorResponse response = new ErrorResponse();
        List<FieldError> errors = List.of(new FieldError("field1", "INVALID", "must not be null"));
        response.setErrors(errors);

        assertThat(response.getErrors()).hasSize(1);
        assertThat(response.getErrors().get(0).getField()).isEqualTo("field1");
    }

    @Test
    void setAndGetTimestamp() {
        ErrorResponse response = new ErrorResponse();
        Instant now = Instant.now();
        response.setTimestamp(now);

        assertThat(response.getTimestamp()).isEqualTo(now);
    }

    @Test
    void setAndGetPath() {
        ErrorResponse response = new ErrorResponse();
        response.setPath("/api/v1/test");

        assertThat(response.getPath()).isEqualTo("/api/v1/test");
    }

    @Test
    void setErrorsToNull() {
        ErrorResponse response = new ErrorResponse();
        response.setErrors(null);

        assertThat(response.getErrors()).isNull();
    }

}
