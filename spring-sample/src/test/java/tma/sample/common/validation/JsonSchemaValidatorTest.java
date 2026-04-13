package tma.sample.common.validation;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonSchemaValidatorTest {

    private static final String SEARCH_SCHEMA_PATH = "schemas/project/project-search-request.schema.json";
    private static final String CREATE_SCHEMA_PATH = "schemas/project/project-create-request.schema.json";

    private final JsonSchemaValidator jsonSchemaValidator = new JsonSchemaValidator(
            new DefaultResourceLoader(),
            new ObjectMapper()
    );

    @Test
    void validate_shouldPassForValidPayload() {
        Map<String, Object> payload = Map.of(
                "keywords", "infra",
                "pagination", Map.of("page", 1, "pageSize", 10),
                "sort", Map.of("sortBy", "createdAt", "sortOrder", "DESC")
        );

        assertThatCode(() -> jsonSchemaValidator.validate(SEARCH_SCHEMA_PATH, payload))
                .doesNotThrowAnyException();
    }

    @Test
    void validate_shouldFailForInvalidPayload() {
        Map<String, Object> payload = Map.of(
                "pagination", Map.of("page", 0, "pageSize", 10)
        );

        assertThatThrownBy(() -> jsonSchemaValidator.validate(SEARCH_SCHEMA_PATH, payload))
                .isInstanceOf(org.everit.json.schema.ValidationException.class);
    }

    @Test
    void validate_shouldPassForCreatePayloadUsingExternalRefFragment() {
        Map<String, Object> payload = Map.of(
                "name", "Project A",
                "description", "Description",
                "status", "NEW"
        );

        assertThatCode(() -> jsonSchemaValidator.validate(CREATE_SCHEMA_PATH, payload))
                .doesNotThrowAnyException();
    }

    @Test
    void validate_shouldFailForCreatePayloadWhenStatusInvalid() {
        Map<String, Object> payload = Map.of(
                "name", "Project A",
                "description", "Description",
                "status", "INVALID"
        );

        assertThatThrownBy(() -> jsonSchemaValidator.validate(CREATE_SCHEMA_PATH, payload))
                .isInstanceOf(org.everit.json.schema.ValidationException.class);
    }
}

