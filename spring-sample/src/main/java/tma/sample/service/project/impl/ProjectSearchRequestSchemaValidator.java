package tma.sample.service.project.impl;

import lombok.RequiredArgsConstructor;
import org.everit.json.schema.ValidationException;
import org.springframework.stereotype.Component;
import org.springframework.core.MethodParameter;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import tma.sample.common.validation.JsonSchemaValidator;
import tma.sample.dto.project.ProjectSearchRequest;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates project search request payloads against the JSON schema contract.
 * @version 1.0
 * @author Thanh
 */
@Component
@RequiredArgsConstructor
public class ProjectSearchRequestSchemaValidator {

    private static final String SCHEMA_PATH = "schemas/project/project-search-request.schema.json";

    private final JsonSchemaValidator jsonSchemaValidator;

    /**
     * <PRE>
     * 1.Function name:
     *    validate
     *
     * 2.The outline:
     *         Validate project search request by JSON schema.
     *
     * 3.Function explanation:
     *         - Use empty request object when input is null.
     *         - Validate payload by schema validator component.
     *         - Convert schema validation error to method argument validation exception.
     *
     * 4.Remark:
     *         Keep API error contract consistent.
     *
     * </PRE>
     * @param request project search request payload
     * @exception MethodArgumentNotValidException when schema validation fails
     */
    public void validate(ProjectSearchRequest request) throws MethodArgumentNotValidException {
        ProjectSearchRequest payload = request == null ? new ProjectSearchRequest(null, null, null, null) : request;

        try {
            jsonSchemaValidator.validate(SCHEMA_PATH, payload);
        } catch (ValidationException ex) {
            BindingResult bindingResult = new BeanPropertyBindingResult(payload, "projectSearchRequest");
            for (ValidationException violation : flattenViolations(ex)) {
                String field = normalizePointer(violation.getPointerToViolation());
                bindingResult.addError(new org.springframework.validation.FieldError(
                        "projectSearchRequest",
                        field,
                        violation.getErrorMessage()
                ));
            }

            Method method;
            try {
                method = ProjectSearchRequestSchemaValidator.class
                        .getDeclaredMethod("validate", ProjectSearchRequest.class);
            } catch (NoSuchMethodException methodLookupException) {
                throw new IllegalStateException("Unable to resolve validate method for validation exception", methodLookupException);
            }

            throw new MethodArgumentNotValidException(new MethodParameter(method, 0), bindingResult);
        }
    }

    private List<ValidationException> flattenViolations(ValidationException root) {
        List<ValidationException> violations = new ArrayList<>();

        if (root.getCausingExceptions() == null || root.getCausingExceptions().isEmpty()) {
            violations.add(root);
            return violations;
        }

        for (ValidationException cause : root.getCausingExceptions()) {
            violations.addAll(flattenViolations(cause));
        }

        return violations;
    }

    private String normalizePointer(String pointer) {
        if (pointer == null || pointer.isBlank() || "#".equals(pointer)) {
            return "request";
        }

        String normalized = pointer.replace("#/", "").replace('/', '.');
        return normalized.isBlank() ? "request" : normalized;
    }
}

