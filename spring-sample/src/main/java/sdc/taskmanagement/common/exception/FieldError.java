package sdc.taskmanagement.common.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(name = "FieldError", description = "Detailed field-level validation error")
public class FieldError {

    @Schema(description = "Field name", example = "name")
    private String field;
    @Schema(description = "Validation code", example = "INVALID")
    private String code;
    @Schema(description = "Validation message", example = "must not be blank")
    private String message;
}
