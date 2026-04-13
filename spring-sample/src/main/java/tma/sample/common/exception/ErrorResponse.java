package tma.sample.common.exception;

import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
public class ErrorResponse {

    private String code;
    private String message;
    private List<FieldError> errors;
    private Instant timestamp;
    private String path;

}
