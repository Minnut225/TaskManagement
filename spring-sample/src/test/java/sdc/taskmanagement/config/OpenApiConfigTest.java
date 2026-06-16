package sdc.taskmanagement.config;

import io.swagger.v3.oas.models.OpenAPI;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void customOpenAPI_shouldContainInfoAndSecurityScheme() {
        OpenAPI openAPI = config.customOpenAPI();

        assertThat(openAPI).isNotNull();
        assertThat(openAPI.getInfo()).isNotNull();
        assertThat(openAPI.getInfo().getTitle()).isEqualTo("Task Management API");
        assertThat(openAPI.getInfo().getVersion()).isEqualTo("v1");
    }

    @Test
    void customOpenAPI_shouldRegisterBearerSecurityScheme() {
        OpenAPI openAPI = config.customOpenAPI();

        assertThat(openAPI.getComponents()).isNotNull();
        assertThat(openAPI.getComponents().getSecuritySchemes()).containsKey("bearerAuth");
    }

    @Test
    void customOpenAPI_shouldRegisterErrorResponseSchemas() {
        OpenAPI openAPI = config.customOpenAPI();

        assertThat(openAPI.getComponents().getSchemas()).containsKeys("ErrorResponse", "FieldError");
    }

    @Test
    void customOpenAPI_shouldRegisterStandardErrorResponses() {
        OpenAPI openAPI = config.customOpenAPI();

        assertThat(openAPI.getComponents().getResponses()).containsKeys(
                "BadRequest", "ValidationError", "ValidationInfrastructureError",
                "Conflict", "Unauthorized", "Forbidden", "NotFound", "InternalServerError"
        );
    }
}
