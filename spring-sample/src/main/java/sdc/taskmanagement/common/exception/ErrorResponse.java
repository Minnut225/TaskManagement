package sdc.taskmanagement.common.exception;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Setter;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@Schema(name = "ErrorResponse", description = "Standard error payload returned by GlobalExceptionHandler")
public class ErrorResponse {

    @Schema(description = "Application error code", example = "COMMON_400_BAD_REQUEST")
    private String code;
    @Schema(description = "Human-readable error message", example = "Bad request")
    private String message;
    @ArraySchema(schema = @Schema(implementation = FieldError.class), arraySchema = @Schema(description = "Field-level validation errors when present"))
    private List<FieldError> errors;
    @Schema(description = "UTC timestamp of the error", example = "2026-04-06T10:15:30Z")
    private Instant timestamp;
    @Schema(description = "Request path that caused the error", example = "/api/v1/projects/search")
    private String path;

}
