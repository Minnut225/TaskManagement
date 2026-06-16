package sdc.taskmanagement.common.validation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.EmailErrorCode;

import org.everit.json.schema.ValidationException;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Schema validator for raw email payloads.
 * @version 1.0
 * @author Thanh
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailSchemaValidator {

    private final JsonSchemaValidator jsonSchemaValidator;

    /**
     * <PRE>
     * 1.Function name:
     *    validate
     *
     * 2.The outline:
     *         Validate raw payload map against schema.
     *
     * 3.Function explanation:
     *         Use Everit schema validator before map-to-DTO conversion and normalize failures as business exception.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param schemaName classpath-relative schema path
     * @param rawData raw map payload
     * @exception BusinessException when schema validation fails
     */
    public void validate(String schemaName, Map<String, Object> rawData) {
        try {
            log.debug("email: {}", rawData);
            jsonSchemaValidator.validate(schemaName, rawData);
        } catch (ValidationException ex) {
            throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
        }
    }
}

