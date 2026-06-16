package sdc.taskmanagement.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class AccessDeniedHandlerImplTest {

    private AccessDeniedHandlerImpl handler;
    private HttpServletRequest request;
    private HttpServletResponse response;
    private AccessDeniedException exception;
    private StringWriter stringWriter;

    @BeforeEach
    void setUp() throws Exception {
        handler = new AccessDeniedHandlerImpl();
        request = mock(HttpServletRequest.class);
        response = mock(HttpServletResponse.class);
        exception = new AccessDeniedException("Access is denied");

        stringWriter = new StringWriter();
        PrintWriter writer = new PrintWriter(stringWriter);

        when(request.getRequestURI()).thenReturn("/api/v1/admin/users");
        when(response.getWriter()).thenReturn(writer);
    }

    @Test
    void handle_shouldSetStatus403() throws Exception {
        handler.handle(request, response, exception);

        verify(response).setStatus(403);
    }

    @Test
    void handle_shouldSetContentTypeJson() throws Exception {
        handler.handle(request, response, exception);

        verify(response).setContentType("application/json");
    }

    @Test
    void handle_shouldWriteJsonErrorResponse() throws Exception {
        handler.handle(request, response, exception);

        String json = stringWriter.toString();
        assertThat(json)
                .contains("COMMON_403_FORBIDDEN")
                .contains("Forbidden")
                .contains("/api/v1/admin/users")
                .contains("timestamp");
    }

    @Test
    void handle_shouldWriteValidJson() throws Exception {
        handler.handle(request, response, exception);

        String json = stringWriter.toString();
        ObjectMapper mapper = new ObjectMapper();
        com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(json);

        assertThat(node.get("code").asText()).isEqualTo("COMMON_403_FORBIDDEN");
        assertThat(node.get("message").asText()).isEqualTo("Forbidden");
        assertThat(node.get("path").asText()).isEqualTo("/api/v1/admin/users");
        assertThat(node.get("timestamp")).isNotNull();
        assertThat(node.get("errors").isNull()).isTrue();
    }

    @Test
    void handle_withDifferentPath_shouldReflectInResponse() throws Exception {
        when(request.getRequestURI()).thenReturn("/api/v1/projects/123");

        handler.handle(request, response, exception);

        String json = stringWriter.toString();
        assertThat(json).contains("/api/v1/projects/123");
    }

    @Test
    void handle_withDifferentExceptionMessage_shouldLogPathAndMessage() throws Exception {
        AccessDeniedException ex = new AccessDeniedException("Custom forbidden message");

        handler.handle(request, response, ex);

        String json = stringWriter.toString();
        assertThat(json).contains("COMMON_403_FORBIDDEN");
    }
}
