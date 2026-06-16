package sdc.taskmanagement.common.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.validation.JsonSchemaValidator;

import java.lang.reflect.Method;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchemaValidationAspectTest {

    @Mock
    private JsonSchemaValidator jsonSchemaValidator;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private MethodSignature methodSignature;

    @InjectMocks
    private SchemaValidationAspect aspect;

    @BeforeEach
    void setUp() {
        lenient().when(joinPoint.getSignature()).thenReturn(methodSignature);
    }

    @Test
    void validateAnnotatedRequestPayloads_withValidPayload_shouldValidateAndProceed() throws Throwable {
        Object payload = new TestPayload(TEST_VALUE);
        Method method = TestController.class.getMethod("create", Object.class);

        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(new Object[]{payload});
        when(joinPoint.proceed()).thenReturn(SUCCESS_RESULT);

        Object result = aspect.validateAnnotatedRequestPayloads(joinPoint);

        assertThat(result).isEqualTo(SUCCESS_RESULT);
        verify(jsonSchemaValidator).validate(TEST_SCHEMA_PATH, payload);
    }

    @Test
    void validateAnnotatedRequestPayloads_withNoAnnotation_shouldProceedWithoutValidation() throws Throwable {
        Method method = TestController.class.getMethod("noValidation", Object.class);

        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.proceed()).thenReturn(SUCCESS_RESULT);

        Object result = aspect.validateAnnotatedRequestPayloads(joinPoint);

        assertThat(result).isEqualTo(SUCCESS_RESULT);
        verifyNoInteractions(jsonSchemaValidator);
    }

    @Test
    void validateAnnotatedRequestPayloads_withAnnotatedParam_shouldValidateAndProceed() throws Throwable {
        Object payload = new TestPayload(TEST_VALUE);
        Method method = TestController.class.getMethod("mixedParams", Object.class);

        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(new Object[]{payload});
        when(joinPoint.proceed()).thenReturn(SUCCESS_RESULT);

        Object result = aspect.validateAnnotatedRequestPayloads(joinPoint);

        assertThat(result).isEqualTo(SUCCESS_RESULT);
        verify(jsonSchemaValidator).validate(TEST_SCHEMA_PATH, payload);
    }

    @Test
    void validateAnnotatedRequestPayloads_withNullPayloadAndTreatNullAsEmptyObject_shouldValidateEmptyMap() throws Throwable {
        Method method = TestController.class.getMethod("create", Object.class);

        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(new Object[]{null});
        when(joinPoint.proceed()).thenReturn(SUCCESS_RESULT);

        Object result = aspect.validateAnnotatedRequestPayloads(joinPoint);

        assertThat(result).isEqualTo(SUCCESS_RESULT);
        verify(jsonSchemaValidator).validate(TEST_SCHEMA_PATH, Collections.emptyMap());
    }

    @Test
    void validateAnnotatedRequestPayloads_withNullPayloadAndTreatNullAsEmptyObjectFalse_shouldValidateNull() throws Throwable {
        Method method = TestController.class.getMethod("createTreatNullFalse", Object.class);

        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(new Object[]{null});
        when(joinPoint.proceed()).thenReturn(SUCCESS_RESULT);

        Object result = aspect.validateAnnotatedRequestPayloads(joinPoint);

        assertThat(result).isEqualTo(SUCCESS_RESULT);
        verify(jsonSchemaValidator).validate(TEST_SCHEMA_PATH, null);
    }

    @Test
    void validateAnnotatedRequestPayloads_whenValidationFails_shouldPropagateException() throws Throwable {
        Object payload = new TestPayload("invalid");
        Method method = TestController.class.getMethod("create", Object.class);

        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(new Object[]{payload});
        doThrow(new RuntimeException("Schema validation failed"))
                .when(jsonSchemaValidator).validate(anyString(), any());

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> aspect.validateAnnotatedRequestPayloads(joinPoint));

        assertThat(thrown.getMessage()).isEqualTo("Schema validation failed");
        verify(joinPoint, never()).proceed();
    }

    @Test
    void validateAnnotatedRequestPayloads_shouldCacheMethodMetadata() throws Throwable {
        Object payload = new TestPayload(TEST_VALUE);
        Method method = TestController.class.getMethod("create", Object.class);

        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(new Object[]{payload});
        when(joinPoint.proceed()).thenReturn(SUCCESS_RESULT);

        // First call - scans reflection
        aspect.validateAnnotatedRequestPayloads(joinPoint);
        // Second call - uses cache
        aspect.validateAnnotatedRequestPayloads(joinPoint);

        verify(jsonSchemaValidator, times(2)).validate(TEST_SCHEMA_PATH, payload);
    }

    @Test
    void validateAnnotatedRequestPayloads_whenProceedThrows_shouldPropagate() throws Throwable {
        Method method = TestController.class.getMethod("noValidation", Object.class);

        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.proceed()).thenThrow(new RuntimeException("Controller error"));

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> aspect.validateAnnotatedRequestPayloads(joinPoint));

        assertThat(thrown.getMessage()).isEqualTo("Controller error");
    }

    // Helper classes
    private record TestPayload(String name) {
    }

    private static final String TEST_SCHEMA_PATH = "schemas/test.json";
    private static final String SUCCESS_RESULT = "success";
    private static final String TEST_VALUE = "test";

    @SuppressWarnings("unused")
    private static class TestController {
        public Object create(
                @SchemaValidated(schemaPath = TEST_SCHEMA_PATH) Object payload) {
            return payload;
        }

        public Object createTreatNullFalse(
                @SchemaValidated(schemaPath = TEST_SCHEMA_PATH, treatNullAsEmptyObject = false) Object payload) {
            return payload;
        }

        public Object noValidation(Object payload) {
            return payload;
        }

        public Object mixedParams(
                @SchemaValidated(schemaPath = TEST_SCHEMA_PATH) Object payload) {
            return payload;
        }
    }
}
