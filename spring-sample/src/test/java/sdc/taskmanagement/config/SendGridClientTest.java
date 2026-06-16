package sdc.taskmanagement.config;

import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.EmailErrorCode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendGridClientTest {

    @Mock
    private SendGrid sendGrid;

    @Mock
    private SendGridProperties sendGridProperties;

    @InjectMocks
    private SendGridClient sendGridClient;

    @Test
    void send_shouldThrowWhenFromEmailIsNotConfigured() {
        when(sendGridProperties.getFromEmail()).thenReturn(" ");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> sendGridClient.send("recipient@example.com", "Subject", "<html>content</html>"));

        assertEquals(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED, exception.getErrorCode());
        verifyNoInteractions(sendGrid);
    }

    @Test
    void send_shouldUseDefaultSubjectAndSendSuccessfullyWhenSubjectIsBlank() throws Exception {
        givenValidFromConfiguration();
        Response response = mockSuccessfulResponse(202);
        when(sendGrid.api(any(Request.class))).thenReturn(response);

        sendGridClient.send("recipient@example.com", "  ", "<html>content</html>");

        verify(sendGrid).api(any(Request.class));
    }

    @Test
    void send_shouldThrowWhenProviderReturnsLowStatusCode() throws Exception {
        givenValidFromConfiguration();
        Response response = mockSuccessfulResponse(100);
        when(sendGrid.api(any(Request.class))).thenReturn(response);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> sendGridClient.send("recipient@example.com", "Subject", "<html>content</html>"));

        assertEquals(EmailErrorCode.EMAIL_SEND_FAILED, exception.getErrorCode());
        verify(sendGrid).api(any(Request.class));
    }

    @Test
    void send_shouldThrowWhenProviderReturnsHighStatusCode() throws Exception {
        givenValidFromConfiguration();
        Response response = mockSuccessfulResponse(400);
        when(sendGrid.api(any(Request.class))).thenReturn(response);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> sendGridClient.send("recipient@example.com", "Subject", "<html>content</html>"));

        assertEquals(EmailErrorCode.EMAIL_SEND_FAILED, exception.getErrorCode());
        verify(sendGrid).api(any(Request.class));
    }

    @Test
    void send_shouldThrowWhenSendGridApiThrowsIOException() throws Exception {
        givenValidFromConfiguration();
        when(sendGrid.api(any(Request.class))).thenThrow(new IOException("boom"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> sendGridClient.send("recipient@example.com", "Subject", "<html>content</html>"));

        assertEquals(EmailErrorCode.EMAIL_SEND_FAILED, exception.getErrorCode());
        verify(sendGrid).api(any(Request.class));
    }

    private void givenValidFromConfiguration() {
        when(sendGridProperties.getFromEmail()).thenReturn("noreply@example.com");
        when(sendGridProperties.getFromName()).thenReturn("Task Management");
    }

    private static Response mockSuccessfulResponse(int statusCode) {
        Response response = org.mockito.Mockito.mock(Response.class);
        when(response.getStatusCode()).thenReturn(statusCode);
        return response;
    }
}