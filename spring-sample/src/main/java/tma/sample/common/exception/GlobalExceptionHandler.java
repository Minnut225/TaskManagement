package tma.sample.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(
            BusinessException ex,
            HttpServletRequest request
    ) {
        BaseErrorCode error = ex.getErrorCode();

        ErrorResponse response = new ErrorResponse();
        response.setCode(error.getCode());
        response.setMessage(error.getMessage());
        response.setTimestamp(Instant.now());
        response.setPath(request.getRequestURI());

        log.warn("Business error: code={}, path={}, message={}",
                ex.getErrorCode().getCode(),
                request.getRequestURI(),
                ex.getMessage());

        return ResponseEntity
                .status(error.getStatus())
                .body(response);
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
        List<FieldError> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(e -> new FieldError(
                        e.getField(),
                        "INVALID",
                        e.getDefaultMessage()
                ))
                .toList();

        ErrorResponse response = new ErrorResponse();
        response.setCode(CommonErrorCode.VALIDATION_ERROR.getCode());
        response.setMessage("Validation failed");
        response.setErrors(errors);
        response.setTimestamp(Instant.now());
        response.setPath(request.getRequestURI());

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnknown(
            Exception ex,
            HttpServletRequest request
    ) {
        ErrorResponse response = new ErrorResponse();
        response.setCode(CommonErrorCode.INTERNAL_ERROR.getCode());
        response.setMessage(CommonErrorCode.INTERNAL_ERROR.getMessage());
        response.setTimestamp(Instant.now());
        response.setPath(request.getRequestURI());

        log.error("System error at path={} ", request.getRequestURI(), ex);

        return ResponseEntity.status(500).body(response);
    }
}
