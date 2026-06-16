package sdc.taskmanagement.common.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.EmailErrorCode;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailSchemaValidatorTest {

    @Mock
    private JsonSchemaValidator jsonSchemaValidator;

    @InjectMocks
    private EmailSchemaValidator emailSchemaValidator;

    private static final String SCHEMA_NAME = "schemas/email-template.json";

    @Test
    void validate_withValidData_shouldPass() {
        Map<String, Object> rawData = Map.of("subject", "Hello", "body", "World");

        emailSchemaValidator.validate(SCHEMA_NAME, rawData);

        verify(jsonSchemaValidator).validate(SCHEMA_NAME, rawData);
    }

    @Test
    void validate_withInvalidData_shouldThrowBusinessException() {
        Map<String, Object> rawData = Map.of("subject", "Hello");
        doThrow(createValidationException("Invalid data"))
                .when(jsonSchemaValidator).validate(SCHEMA_NAME, rawData);

        assertThatThrownBy(() -> emailSchemaValidator.validate(SCHEMA_NAME, rawData))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT));
    }

    @Test
    void validate_withEmptyData_shouldPass() {
        Map<String, Object> rawData = Map.of();

        emailSchemaValidator.validate(SCHEMA_NAME, rawData);

        verify(jsonSchemaValidator).validate(SCHEMA_NAME, rawData);
    }

    @Test
    void validate_shouldPassSchemaNameCorrectly() {
        Map<String, Object> rawData = Map.of("key", "value");

        emailSchemaValidator.validate("custom-schema.json", rawData);

        verify(jsonSchemaValidator).validate("custom-schema.json", rawData);
    }

    private static RuntimeException createValidationException(String message) {
        try {
            return (RuntimeException) Class.forName("org.everit.json.schema.ValidationException")
                    .getConstructor(String.class)
                    .newInstance(message);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("Unable to create validation exception", ex);
        }
    }
}
