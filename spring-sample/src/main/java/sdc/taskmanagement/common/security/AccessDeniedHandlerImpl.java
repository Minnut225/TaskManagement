package sdc.taskmanagement.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import sdc.taskmanagement.common.exception.ErrorResponse;
import sdc.taskmanagement.enums.CommonErrorCode;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.time.Instant;

/**
 * Custom AccessDeniedHandler to return standardized JSON error payload for 403 responses.
 * @version 1.0
 * @author Thanh
 */
public class AccessDeniedHandlerImpl implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(AccessDeniedHandlerImpl.class);
    private final ObjectMapper objectMapper;

    public AccessDeniedHandlerImpl() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, org.springframework.security.access.AccessDeniedException accessDeniedException) throws IOException, ServletException {
        String path = request.getRequestURI();
        log.warn("Access denied to path={} message={}", path, accessDeniedException.getMessage());

        ErrorResponse error = new ErrorResponse();
        error.setCode(CommonErrorCode.FORBIDDEN.getCode());
        error.setMessage(CommonErrorCode.FORBIDDEN.getMessage());
        error.setErrors(null);
        error.setTimestamp(Instant.now());
        error.setPath(path);

        response.setStatus(CommonErrorCode.FORBIDDEN.getStatus());
        response.setContentType("application/json");
        response.getWriter().write(objectMapper.writeValueAsString(error));
    }
}
