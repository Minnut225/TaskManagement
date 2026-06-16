package sdc.taskmanagement.common.validation;

import com.fasterxml.jackson.databind.ObjectMapper;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.CommonErrorCode;

import org.everit.json.schema.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JsonSchemaValidatorTest {

    @Mock
    private ResourceLoader resourceLoader;

    @Mock
    private Resource resource;

    private ObjectMapper objectMapper;
    private JsonSchemaValidator validator;

    private static final String SCHEMA_PATH = "schemas/test-schema.json";
    private static final String VALID_SCHEMA = """
            {
                "$schema": "http://json-schema.org/draft-07/schema#",
                "type": "object",
                "properties": {
                    "name": { "type": "string" }
                },
                "required": ["name"]
            }
            """;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.setSerializationInclusion(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL);
        validator = new JsonSchemaValidator(resourceLoader, objectMapper);
    }

    @Test
    void validate_withValidPayload_shouldPass() throws Exception {
        InputStream schemaStream = new ByteArrayInputStream(VALID_SCHEMA.getBytes(StandardCharsets.UTF_8));
        when(resourceLoader.getResource("classpath:" + SCHEMA_PATH)).thenReturn(resource);
        when(resource.getInputStream()).thenReturn(schemaStream);
        when(resource.getURL()).thenReturn(new java.net.URL("file:///test-schema.json"));

        Map<String, Object> payload = Map.of("name", "John");

        // Should not throw
        validator.validate(SCHEMA_PATH, payload);
    }

    @Test
    void validate_withInvalidPayload_shouldThrowValidationException() throws Exception {
        InputStream schemaStream = new ByteArrayInputStream(VALID_SCHEMA.getBytes(StandardCharsets.UTF_8));
        when(resourceLoader.getResource("classpath:" + SCHEMA_PATH)).thenReturn(resource);
        when(resource.getInputStream()).thenReturn(schemaStream);
        when(resource.getURL()).thenReturn(new java.net.URL("file:///test-schema.json"));

        Map<String, Object> payload = Map.of("name", 123); // wrong type

        assertThatThrownBy(() -> validator.validate(SCHEMA_PATH, payload))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void validate_whenSchemaNotFound_shouldThrowBusinessException() throws Exception {
        when(resourceLoader.getResource("classpath:" + SCHEMA_PATH)).thenReturn(resource);
        when(resource.getInputStream()).thenThrow(new RuntimeException("Schema not found"));

        Map<String, Object> payload = Map.of("name", "John");

        assertThatThrownBy(() -> validator.validate(SCHEMA_PATH, payload))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(CommonErrorCode.VALIDATION_INFRASTRUCTURE_ERROR));
    }

    @Test
    void validate_shouldCacheSchemaAfterFirstLoad() throws Exception {
        InputStream schemaStream = new ByteArrayInputStream(VALID_SCHEMA.getBytes(StandardCharsets.UTF_8));
        when(resourceLoader.getResource("classpath:" + SCHEMA_PATH)).thenReturn(resource);
        when(resource.getInputStream()).thenReturn(schemaStream);
        when(resource.getURL()).thenReturn(new java.net.URL("file:///test-schema.json"));

        Map<String, Object> payload = Map.of("name", "John");

        // First call loads schema
        validator.validate(SCHEMA_PATH, payload);
        // Second call uses cache
        validator.validate(SCHEMA_PATH, payload);

        verify(resourceLoader, times(1)).getResource("classpath:" + SCHEMA_PATH);
    }

    @Test
    void validate_withMultipleSchemaPaths_shouldLoadBoth() throws Exception {
        String schema1 = VALID_SCHEMA;
        String schema2 = """
                {
                    "$schema": "http://json-schema.org/draft-07/schema#",
                    "type": "object",
                    "properties": {
                        "email": { "type": "string", "format": "email" }
                    }
                }
                """;

        Resource resource2 = mock(Resource.class);

        when(resourceLoader.getResource("classpath:schemas/schema1.json")).thenReturn(resource);
        when(resource.getInputStream()).thenReturn(new ByteArrayInputStream(schema1.getBytes(StandardCharsets.UTF_8)));
        when(resource.getURL()).thenReturn(new java.net.URL("file:///schema1.json"));

        when(resourceLoader.getResource("classpath:schemas/schema2.json")).thenReturn(resource2);
        when(resource2.getInputStream()).thenReturn(new ByteArrayInputStream(schema2.getBytes(StandardCharsets.UTF_8)));
        when(resource2.getURL()).thenReturn(new java.net.URL("file:///schema2.json"));

        validator.validate("schemas/schema1.json", Map.of("name", "John"));
        validator.validate("schemas/schema2.json", Map.of());

        verify(resourceLoader, times(1)).getResource("classpath:schemas/schema1.json");
        verify(resourceLoader, times(1)).getResource("classpath:schemas/schema2.json");
    }

    @Test
    void validate_withNullPayload_shouldThrow() {
        when(resourceLoader.getResource("classpath:" + SCHEMA_PATH)).thenReturn(resource);

        assertThatThrownBy(() -> validator.validate(SCHEMA_PATH, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(CommonErrorCode.VALIDATION_INFRASTRUCTURE_ERROR));
    }
}
