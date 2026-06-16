package sdc.taskmanagement.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import sdc.taskmanagement.common.constant.OpenApiDocConstants;
import sdc.taskmanagement.enums.CommonErrorCode;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAPI configuration for centralized metadata, security schemes, and shared responses.
 * @version 1.0
 * @author Thanh
 */
@Configuration
public class OpenApiConfig {

    private static final String KEY_MESSAGE = "message";
    private static final String KEY_ERRORS = "errors";
    private static final String SCHEMA_TYPE_STRING = "string";

    /**
     * <PRE>
     * 1.Function name:
     *    customOpenAPI
     *
     * 2.The outline:
     *         Build the OpenAPI document for Swagger UI and API docs.
     *
     * 3.Function explanation:
     *         - Define API metadata such as title and version.
     *         - Register JWT bearer authentication scheme.
     *         - Register reusable standard error responses in components.
     *
     * 4.Remark:
     *         Shared responses help keep controller annotations concise.
     *
     * </PRE>
     * @return configured OpenAPI instance
     */
    @Bean
    public OpenAPI customOpenAPI() {
        Components components = new Components()
                .addSecuritySchemes(OpenApiDocConstants.SECURITY_SCHEME_BEARER,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT"))
                // Register error response schemas
                .addSchemas("ErrorResponse", buildErrorResponseSchema())
                .addSchemas("FieldError", buildFieldErrorSchema())
                .addResponses("BadRequest", buildErrorApiResponse(
                        "Invalid request payload",
                        CommonErrorCode.BAD_REQUEST.getCode(),
                        CommonErrorCode.BAD_REQUEST.getMessage(),
                        "/path/to/bad/request/error",
                        true
                ))
                .addResponses("ValidationError", buildErrorApiResponse(
                        "Validation error",
                        CommonErrorCode.VALIDATION_ERROR.getCode(),
                        CommonErrorCode.VALIDATION_ERROR.getMessage(),
                        "/path/to/validation/error",
                        true
                ))
                .addResponses("ValidationInfrastructureError", buildErrorApiResponse(
                        "Validation infrastructure error",
                        CommonErrorCode.VALIDATION_INFRASTRUCTURE_ERROR.getCode(),
                        CommonErrorCode.VALIDATION_INFRASTRUCTURE_ERROR.getMessage(),
                        "/path/to/validation/infrastructure/error",
                        false
                ))
                .addResponses("Conflict", buildErrorApiResponse(
                        "Conflict",
                        CommonErrorCode.CONFLICT.getCode(),
                        CommonErrorCode.CONFLICT.getMessage(),
                        "/path/to/conflict/error",
                        false
                ))
                .addResponses("Unauthorized", buildErrorApiResponse(
                        "Unauthorized",
                        CommonErrorCode.UNAUTHORIZED.getCode(),
                        CommonErrorCode.UNAUTHORIZED.getMessage(),
                        "/path/to/unauthorized/error",
                        false
                ))
                .addResponses("Forbidden", buildErrorApiResponse(
                        "Access denied",
                        CommonErrorCode.FORBIDDEN.getCode(),
                        CommonErrorCode.FORBIDDEN.getMessage(),
                        "/path/to/forbidden/error",
                        false
                ))
                .addResponses("NotFound", buildErrorApiResponse(
                        "Resource not found",
                        CommonErrorCode.NOT_FOUND.getCode(),
                        CommonErrorCode.NOT_FOUND.getMessage(),
                        "/path/to/notfound/error",
                        false
                ))
                .addResponses("InternalServerError", buildErrorApiResponse(
                        "Internal server error",
                        CommonErrorCode.INTERNAL_ERROR.getCode(),
                        CommonErrorCode.INTERNAL_ERROR.getMessage(),
                        "/path/to/internal/error",
                        false
                ));

        return new OpenAPI()
                .info(new Info()
                        .title("Task Management API")
                        .version("v1")
                        .description("REST APIs for authentication, user management, and projects."))
                .components(components);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildErrorApiResponse
     *
     * 2.The outline:
     *         Create a reusable OpenAPI response object for standardized errors.
     *
     * 3.Function explanation:
     *         - Build JSON response content.
     *         - Reference ErrorResponse schema from generated components.
     *         - Populate an example that mirrors GlobalExceptionHandler response shape.
     *         - Attach a readable description for Swagger UI.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param description short error response description
     * @param code error code from BaseErrorCode implementation
     * @param message readable error message
     * @param path sample path for the example payload
     * @param includeFieldErrors true when validation-like field errors should be shown
     * @return OpenAPI ApiResponse with ErrorResponse schema
     */
    private ApiResponse buildErrorApiResponse(
            String description,
            String code,
            String message,
            String path,
            boolean includeFieldErrors
    ) {
        return new ApiResponse()
                .description(description)
                .content(new Content().addMediaType(
                        "application/json",
                        new MediaType()
                                .schema(new Schema<>().$ref("#/components/schemas/ErrorResponse"))
                                .example(buildErrorExample(code, message, path, includeFieldErrors))
                ));
    }


    /**
     * <PRE>
     * 1.Function name:
     *    buildErrorExample
     *
     * 2.The outline:
     *         Build sample payload using the same fields as ErrorResponse.
     *
     * 3.Function explanation:
     *         - Add base fields: code, message, timestamp, and path.
     *         - Optionally include field-level errors for validation-style failures.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param code error code value
     * @param message error message value
     * @param path sample request path
     * @param includeFieldErrors true when validation errors should be included
     * @return map representation for Swagger example
     */
    private Map<String, Object> buildErrorExample(
            String code,
            String message,
            String path,
            boolean includeFieldErrors
    ) {
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("code", code);
        example.put(KEY_MESSAGE, message);
        if (includeFieldErrors) {
            example.put(KEY_ERRORS, List.of(Map.of(
                    "field", "name",
                    "code", "INVALID",
                    KEY_MESSAGE, "must not be blank"
            )));
        } else {
            example.put(KEY_ERRORS, null);
        }
        example.put("timestamp", "2026-04-06T10:15:30Z");
        example.put("path", path);
        return example;
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildErrorResponseSchema
     *
     * 2.The outline:
     *         Build ErrorResponse schema for OpenAPI components.
     *
     * 3.Function explanation:
     *         - Define schema properties matching ErrorResponse fields.
     *         - Include descriptions and example values.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @return Schema for ErrorResponse
     */
    @SuppressWarnings("unchecked")
    private Schema<?> buildErrorResponseSchema() {
        return new Schema<>()
                .name("ErrorResponse")
                .description("Standard error payload returned by GlobalExceptionHandler")
                .type("object")
                .addProperty("code", new Schema<>()
                        .type(SCHEMA_TYPE_STRING)
                        .description("Application error code")
                        .example("COMMON_400_BAD_REQUEST"))
                .addProperty(KEY_MESSAGE, new Schema<>()
                        .type(SCHEMA_TYPE_STRING)
                        .description("Human-readable error message")
                        .example("Bad request"))
                .addProperty(KEY_ERRORS, new Schema<>()
                        .type("array")
                        .description("Field-level validation errors when present")
                        .items(new Schema<>().$ref("#/components/schemas/FieldError")))
                .addProperty("timestamp", new Schema<>()
                        .type(SCHEMA_TYPE_STRING)
                        .format("date-time")
                        .description("UTC timestamp of the error")
                        .example("2026-04-06T10:15:30Z"))
                .addProperty("path", new Schema<>()
                        .type(SCHEMA_TYPE_STRING)
                        .description("Request path that caused the error")
                        .example("/api/v1/projects/search"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildFieldErrorSchema
     *
     * 2.The outline:
     *         Build FieldError schema for OpenAPI components.
     *
     * 3.Function explanation:
     *         - Define schema properties matching FieldError fields.
     *         - Include descriptions and example values.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @return Schema for FieldError
     */
    private Schema<?> buildFieldErrorSchema() {
        return new Schema<>()
                .name("FieldError")
                .description("Detailed field-level validation error")
                .type("object")
                .addProperty("field", new Schema<>()
                        .type(SCHEMA_TYPE_STRING)
                        .description("Field name")
                        .example("name"))
                .addProperty("code", new Schema<>()
                        .type(SCHEMA_TYPE_STRING)
                        .description("Validation code")
                        .example("INVALID"))
                .addProperty(KEY_MESSAGE, new Schema<>()
                        .type(SCHEMA_TYPE_STRING)
                        .description("Validation message")
                        .example("must not be blank"));
    }
}

