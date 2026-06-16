package sdc.taskmanagement.common.validation;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.CommonErrorCode;

import org.everit.json.schema.Schema;
import org.everit.json.schema.loader.SchemaLoader;
import org.json.JSONObject;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Utility component that loads and validates payloads against JSON Schemas using Everit.
 * @version 1.0
 * @author Thanh
 */
@Component
@RequiredArgsConstructor
public class JsonSchemaValidator {

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;

    private final Map<String, Schema> schemaCache = new ConcurrentHashMap<>();

    /**
     * <PRE>
     * 1.Function name:
     *    validate
     *
     * 2.The outline:
     *         Validate payload object against JSON schema.
     *
     * 3.Function explanation:
     *         - Load schema from cache or classpath when first used.
     *         - Convert payload object to JSON object.
     *         - Execute Everit schema validation.
     *
     * 4.Remark:
     *         Schema cache improves performance for repeated validations.
     *
     * </PRE>
     * @param schemaPath classpath-relative schema path
     * @param payload payload object to validate
     * @exception org.everit.json.schema.ValidationException when payload violates schema constraints
     */
    public void validate(String schemaPath, Object payload) {
        Schema schema = schemaCache.computeIfAbsent(schemaPath, this::loadSchema);
        schema.validate(toJson(payload));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    loadSchema
     *
     * 2.The outline:
     *         Load and compile JSON schema file from classpath.
     *
     * 3.Function explanation:
     *         - Resolve schema resource from classpath.
     *         - Read schema content via input stream.
     *         - Parse and build Everit Schema instance.
     *
     * 4.Remark:
     *         IO errors are wrapped to runtime exception.
     *
     * </PRE>
     * @param schemaPath classpath-relative schema path
     * @return compiled schema instance
     * @exception BusinessException when schema cannot be loaded or compiled
     */
    private Schema loadSchema(String schemaPath) {
        Resource resource = resourceLoader.getResource("classpath:" + schemaPath);

        try (InputStream inputStream = resource.getInputStream()) {
            String schemaContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            JSONObject rawSchema = new JSONObject(schemaContent);
            String resolutionScope = resource.getURL().toExternalForm();
            return SchemaLoader.builder()
                    .schemaJson(rawSchema)
                    .resolutionScope(resolutionScope)
                    .build()
                    .load()
                    .build();
        } catch (IOException | RuntimeException ex) {
            throw new BusinessException(CommonErrorCode.VALIDATION_INFRASTRUCTURE_ERROR, ex);
        }
    }

    /**
     * <PRE>
     * 1.Function name:
     *    toJson
     *
     * 2.The outline:
     *         Convert payload object to JSONObject.
     *
     * 3.Function explanation:
     *         - Serialize payload with NON_NULL policy.
     *         - Create JSONObject from serialized string.
     *         - Return JSONObject for schema validation.
     *
     * 4.Remark:
     *         Null fields are excluded to match optional schema fields.
     *
     * </PRE>
     * @param payload payload object to serialize
     * @return serialized JSON object
     * @exception BusinessException when serialization fails
     */
    private JSONObject toJson(Object payload) {
        try {
            String json = objectMapper
                    .copy()
                    .setSerializationInclusion(JsonInclude.Include.NON_NULL)
                    .writeValueAsString(payload);
            return new JSONObject(json);
        } catch (JsonProcessingException ex) {
            throw new BusinessException(CommonErrorCode.VALIDATION_INFRASTRUCTURE_ERROR, ex);
        }
    }
}

