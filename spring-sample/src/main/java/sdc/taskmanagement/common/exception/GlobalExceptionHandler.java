package sdc.taskmanagement.common.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import jakarta.servlet.http.HttpServletRequest;
import org.everit.json.schema.ValidationException;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;
import sdc.taskmanagement.enums.CommonErrorCode;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String VALIDATION_FAILED_MESSAGE = "Validation failed";
    private static final String FIELD_INVALID_CODE = "INVALID";
    private static final String REQUEST_FIELD = "request";
    private static final String UNKNOWN_FIELD = "unknown";
    private static final String SCHEMA_POINTER_PREFIX = "#/";
    private static final String MESSAGE_SUFFIX = ", message=";

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(
            BusinessException ex,
            HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        BaseErrorCode error = ex.getErrorCode();
        logBusinessError(ex, path);
        return buildErrorResponse(error, error.getMessage(), null, path);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    handleValidation
     *
     * 2.The outline:
     *         Handle request validation errors and build standardized error response.
     *
     * 3.Function explanation:
     *         - Read field errors from MethodArgumentNotValidException.
     *         - Map errors to API FieldError model with INVALID code.
     *         - Return HTTP 400 response with validation error metadata.
     *
     * 4.Remark:
     *         Used for both Spring binding validation and schema-validation mapped exceptions.
     *
     * </PRE>
     * @param ex method argument validation exception
     * @param request current HTTP request
     * @return response entity containing validation error details
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        List<FieldError> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::buildBindingFieldError)
                .toList();

        return buildErrorResponse(CommonErrorCode.VALIDATION_ERROR, VALIDATION_FAILED_MESSAGE, errors, path);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableMessage(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        List<FieldError> errors = buildParseErrors(ex);

        ExceptionLogHelper.warnRootCause(
            log,
            ex,
            "Malformed request payload at path=" + path + MESSAGE_SUFFIX + ex.getMessage()
        );
        return buildErrorResponse(CommonErrorCode.BAD_REQUEST, VALIDATION_FAILED_MESSAGE, errors, path);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    handleTypeMismatch
     *
     * 2.The outline:
     *         Handle request parameter and path variable conversion errors.
     *
     * 3.Function explanation:
     *         - Capture Spring type conversion failures such as invalid UUID path variables.
     *         - Return a standardized bad request response with field-level validation metadata.
     *
     * 4.Remark:
     *         Used for malformed path variables and request parameters.
     *
     * </PRE>
     * @param ex method argument type mismatch exception
     * @param request current HTTP request
     * @return response entity containing bad request details
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        String field = ex.getName() == null || ex.getName().isBlank() ? REQUEST_FIELD : ex.getName();
        List<FieldError> errors = List.of(buildFieldError(field, CommonErrorCode.BAD_REQUEST.getMessage()));

        ExceptionLogHelper.warnRootCause(
                log,
                ex,
                "Malformed request parameter at path=" + path + MESSAGE_SUFFIX + ex.getMessage()
        );
        return buildErrorResponse(CommonErrorCode.BAD_REQUEST, VALIDATION_FAILED_MESSAGE, errors, path);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnknown(
            Exception ex,
            HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        logUnknownError(ex, path);
        return buildErrorResponse(CommonErrorCode.INTERNAL_ERROR, CommonErrorCode.INTERNAL_ERROR.getMessage(), null, path);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ErrorResponse> handleJsonSchemaValidation(
            ValidationException ex,
            HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        List<FieldError> errors = ex.getAllMessages()
                .stream()
                .map(this::buildSchemaFieldError)
                .toList();

        return buildErrorResponse(CommonErrorCode.BAD_REQUEST, VALIDATION_FAILED_MESSAGE, errors, path);
    }

    private void logBusinessError(BusinessException ex, String path) {
        ExceptionLogHelper.warnRootCause(
                log,
                ex,
                "Business error: code=" + ex.getErrorCode().getCode() + ", path=" + path + MESSAGE_SUFFIX + ex.getMessage()
        );
    }

    private void logUnknownError(Exception ex, String path) {
        ExceptionLogHelper.errorRootCause(log, ex, "System error at path=" + path + MESSAGE_SUFFIX + ex.getMessage());
    }

    private ResponseEntity<ErrorResponse> buildErrorResponse(
            BaseErrorCode errorCode,
            String message,
            List<FieldError> errors,
            String path
    ) {
        ErrorResponse response = new ErrorResponse();
        response.setCode(errorCode.getCode());
        response.setMessage(message);
        response.setErrors(errors);
        response.setTimestamp(Instant.now());
        response.setPath(path);

        return ResponseEntity.status(errorCode.getStatus()).body(response);
    }

    private String extractField(String message) {
        if (message == null) {
            return UNKNOWN_FIELD;
        }

        int pointerIndex = message.indexOf(SCHEMA_POINTER_PREFIX);
        if (pointerIndex < 0) {
            return UNKNOWN_FIELD;
        }

        int endIndex = message.indexOf(':', pointerIndex);
        if (endIndex < 0) {
            return UNKNOWN_FIELD;
        }

        String field = message.substring(pointerIndex + SCHEMA_POINTER_PREFIX.length(), endIndex).trim();
        return field.isBlank() ? UNKNOWN_FIELD : field;
    }

    private List<FieldError> buildParseErrors(HttpMessageNotReadableException ex) {
        Throwable cause = ex.getCause();
        if (cause instanceof InvalidFormatException invalidFormatException) {
            return List.of(buildParseFieldError(invalidFormatException));
        }

        return List.of(buildFieldError(REQUEST_FIELD, CommonErrorCode.BAD_REQUEST.getMessage()));
    }

    private FieldError buildBindingFieldError(org.springframework.validation.FieldError error) {
        return buildFieldError(error.getField(), error.getDefaultMessage());
    }

    private FieldError buildSchemaFieldError(String message) {
        return buildFieldError(extractField(message), message);
    }

    private FieldError buildParseFieldError(InvalidFormatException invalidFormatException) {
        String fieldPath = invalidFormatException.getPath()
                .stream()
                .map(JsonMappingException.Reference::getFieldName)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.joining("/"));

        if (fieldPath.isBlank()) {
            fieldPath = REQUEST_FIELD;
        }

        String message = "Invalid value for field '" + fieldPath + "'";
        return buildFieldError(fieldPath, message);
    }

    private FieldError buildFieldError(String field, String message) {
        return new FieldError(field, FIELD_INVALID_CODE, message);
    }
}
