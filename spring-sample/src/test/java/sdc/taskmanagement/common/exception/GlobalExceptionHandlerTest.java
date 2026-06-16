package sdc.taskmanagement.common.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.servlet.http.HttpServletRequest;

import org.everit.json.schema.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private GlobalExceptionHandler handler;

    private static final String TEST_PATH = "/api/v1/test";

    @BeforeEach
    void setUp() {
        when(request.getRequestURI()).thenReturn(TEST_PATH);
    }

    // ---- handleBusiness ----

    @Test
    void handleBusiness_shouldReturnErrorResponse() {
        BaseErrorCode errorCode = new BaseErrorCode() {
            @Override
            public String getCode() { return "TEST_400_BUSINESS"; }
            @Override
            public int getStatus() { return 400; }
            @Override
            public String getMessage() { return "Business error occurred"; }
        };
        BusinessException ex = new BusinessException(errorCode);

        ResponseEntity<ErrorResponse> response = handler.handleBusiness(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo("TEST_400_BUSINESS");
        assertThat(response.getBody().getMessage()).isEqualTo("Business error occurred");
        assertThat(response.getBody().getPath()).isEqualTo(TEST_PATH);
        assertThat(response.getBody().getTimestamp()).isNotNull();
    }

    @Test
    void handleBusiness_withDifferentStatus_shouldReflectInResponse() {
        BaseErrorCode errorCode = new BaseErrorCode() {
            @Override
            public String getCode() { return "TEST_404_NOT_FOUND"; }
            @Override
            public int getStatus() { return 404; }
            @Override
            public String getMessage() { return "Resource not found"; }
        };
        BusinessException ex = new BusinessException(errorCode);

        ResponseEntity<ErrorResponse> response = handler.handleBusiness(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().getCode()).isEqualTo("TEST_404_NOT_FOUND");
    }

    // ---- handleValidation ----

    @Test
    void handleValidation_shouldReturnFieldErrors() {
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(
                new FieldError("testObject", "email", "must be a valid email"),
                new FieldError("testObject", "name", "must not be blank")
        ));
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(422);
        assertThat(response.getBody().getMessage()).isEqualTo("Validation failed");
        assertThat(response.getBody().getErrors()).hasSize(2);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("email");
        assertThat(response.getBody().getErrors().get(0).getCode()).isEqualTo("INVALID");
        assertThat(response.getBody().getErrors().get(0).getMessage()).isEqualTo("must be a valid email");
        assertThat(response.getBody().getErrors().get(1).getField()).isEqualTo("name");
        assertThat(response.getBody().getPath()).isEqualTo(TEST_PATH);
    }

    @Test
    void handleValidation_withNoErrors_shouldReturnEmptyErrors() {
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.getFieldErrors()).thenReturn(List.of());
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        when(ex.getBindingResult()).thenReturn(bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertThat(response.getBody().getErrors()).isEmpty();
    }

    // ---- handleUnreadableMessage ----

    @Test
    void handleUnreadableMessage_withInvalidFormatCause_shouldReturnFieldError() {
        InvalidFormatException invalidFormatEx = InvalidFormatException.from(
                null, "Invalid value", "invalid-uuid", java.util.UUID.class);
        invalidFormatEx.prependPath(new JsonMappingException.Reference("testObj", "email"));
        HttpMessageNotReadableException ex = createUnreadableMessage("msg", invalidFormatEx);

        ResponseEntity<ErrorResponse> response = handler.handleUnreadableMessage(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).isEqualTo("Validation failed");
        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("email");
        assertThat(response.getBody().getErrors().get(0).getCode()).isEqualTo("INVALID");
        assertThat(response.getBody().getErrors().get(0).getMessage()).isEqualTo("Invalid value for field 'email'");
    }

    @Test
    void handleUnreadableMessage_withInvalidFormatCauseAndEmptyPath_shouldFallbackToRequest() {
        InvalidFormatException invalidFormatEx = InvalidFormatException.from(
                null, "Invalid value", "bad-value", Integer.class);
        // No path prepended - empty path list
        HttpMessageNotReadableException ex = createUnreadableMessage("msg", invalidFormatEx);

        ResponseEntity<ErrorResponse> response = handler.handleUnreadableMessage(ex, request);

        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("request");
    }

    @Test
    void handleUnreadableMessage_withOtherCause_shouldReturnRequestFieldError() {
        RuntimeException cause = new RuntimeException("Other error");
        HttpMessageNotReadableException ex = createUnreadableMessage("msg", cause);

        ResponseEntity<ErrorResponse> response = handler.handleUnreadableMessage(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("request");
        assertThat(response.getBody().getErrors().get(0).getCode()).isEqualTo("INVALID");
    }

    @Test
    void handleUnreadableMessage_withNullCause_shouldReturnRequestFieldError() {
        HttpMessageNotReadableException ex = createUnreadableMessage("msg", null);

        ResponseEntity<ErrorResponse> response = handler.handleUnreadableMessage(ex, request);

        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("request");
    }

    // ---- handleTypeMismatch ----

    @Test
    void handleTypeMismatch_shouldReturnFieldError() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "invalid-uuid", java.util.UUID.class, "projectId", null, null);

        when(request.getRequestURI()).thenReturn(TEST_PATH);

        ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).isEqualTo("Validation failed");
        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("projectId");
        assertThat(response.getBody().getErrors().get(0).getCode()).isEqualTo("INVALID");
    }

    @Test
    void handleTypeMismatch_withNullName_shouldFallbackToRequest() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "invalid-uuid", java.util.UUID.class, null, null, null);

        when(request.getRequestURI()).thenReturn(TEST_PATH);

        ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex, request);

        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("request");
    }

    @Test
    void handleTypeMismatch_withBlankName_shouldFallbackToRequest() {
        MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                "invalid-uuid", java.util.UUID.class, "   ", null, null);

        when(request.getRequestURI()).thenReturn(TEST_PATH);

        ResponseEntity<ErrorResponse> response = handler.handleTypeMismatch(ex, request);

        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("request");
    }

    // ---- handleUnknown ----

    @Test
    void handleUnknown_shouldReturnInternalError() {
        Exception ex = new RuntimeException("Unexpected error");

        ResponseEntity<ErrorResponse> response = handler.handleUnknown(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().getCode()).isEqualTo("COMMON_500_INTERNAL_ERROR");
        assertThat(response.getBody().getMessage()).isEqualTo("Internal server error");
        assertThat(response.getBody().getErrors()).isNull();
        assertThat(response.getBody().getPath()).isEqualTo(TEST_PATH);
    }

    @Test
    void handleUnknown_withDifferentException_shouldStillReturnInternalError() {
        Exception ex = new IllegalArgumentException("Bad arg");

        ResponseEntity<ErrorResponse> response = handler.handleUnknown(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().getCode()).isEqualTo("COMMON_500_INTERNAL_ERROR");
    }

    // ---- handleJsonSchemaValidation ----

    @Test
    void handleJsonSchemaValidation_shouldReturnFieldErrors() {
        ValidationException ex = mock(ValidationException.class);
        when(ex.getAllMessages()).thenReturn(List.of("#/email: must match pattern", "#/name: must not be null"));

        ResponseEntity<ErrorResponse> response = handler.handleJsonSchemaValidation(ex, request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().getMessage()).isEqualTo("Validation failed");
        assertThat(response.getBody().getErrors()).hasSize(2);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("email");
        assertThat(response.getBody().getErrors().get(1).getField()).isEqualTo("name");
    }

    @ParameterizedTest
    @MethodSource("jsonSchemaValidationMessages")
    void handleJsonSchemaValidation_withUnparseableMessage_shouldReturnUnknownField(String message) {
        ValidationException ex = mock(ValidationException.class);
        when(ex.getAllMessages()).thenReturn(List.of(message));

        ResponseEntity<ErrorResponse> response = handler.handleJsonSchemaValidation(ex, request);

        assertThat(response.getBody().getErrors()).hasSize(1);
        assertThat(response.getBody().getErrors().get(0).getField()).isEqualTo("unknown");
    }

    @Test
    void handleJsonSchemaValidation_withEmptyMessages_shouldReturnEmptyErrors() {
        ValidationException ex = mock(ValidationException.class);
        when(ex.getAllMessages()).thenReturn(List.of());

        ResponseEntity<ErrorResponse> response = handler.handleJsonSchemaValidation(ex, request);

        assertThat(response.getBody().getErrors()).isEmpty();
    }

    private static Stream<Arguments> jsonSchemaValidationMessages() {
        return Stream.of(
                Arguments.of("general validation error"),
                Arguments.of("#/email must match pattern"),
                Arguments.of("#/ : must not be blank")
        );
    }

    private static HttpMessageNotReadableException createUnreadableMessage(String message, Throwable cause) {
        HttpInputMessage httpInputMessage = mock(HttpInputMessage.class);
        return new HttpMessageNotReadableException(message, cause, httpInputMessage);
    }
}
