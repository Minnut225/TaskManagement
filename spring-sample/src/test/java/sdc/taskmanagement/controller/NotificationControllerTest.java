package sdc.taskmanagement.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.dto.email_log.EmailRecord;
import sdc.taskmanagement.dto.email_log.EmailSearchData;
import sdc.taskmanagement.dto.email_log.UpdateEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailResponse;
import sdc.taskmanagement.enums.EmailStatus;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.service.NotificationService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NotificationController controller;

    @Test
    void sendEmail_shouldDelegateAndWrapResponse() {
        SendEmailRequest request = new SendEmailRequest(
                EmailType.SYSTEM_ANNOUNCEMENT,
                Map.of("message", "Hello"),
                List.of("user@example.com")
        );
        SendEmailResponse expected = new SendEmailResponse(
                1,
                UUID.fromString("11111111-1111-1111-1111-111111111111")
        );

        when(notificationService.sendEmail(request)).thenReturn(expected);

        ResponseEntity<ApiResponse<SendEmailResponse>> response = controller.sendEmail(request);

        verify(notificationService).sendEmail(request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Send emails success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void searchEmails_shouldAllowNullRequestAndWrapResponse() {
        EmailSearchData expected = new EmailSearchData(
                List.of(new EmailRecord(
                        UUID.fromString("22222222-2222-2222-2222-222222222222"),
                        "user@example.com",
                        "Welcome",
                        "REGISTRATION",
                        Map.of("name", "Thanh"),
                        UUID.fromString("33333333-3333-3333-3333-333333333333"),
                        "{\"subject\":\"Welcome\"}",
                        1,
                        EmailStatus.SENT,
                        null,
                        UUID.fromString("44444444-4444-4444-4444-444444444444"),
                        OffsetDateTime.parse("2026-04-01T08:00:00Z"),
                        OffsetDateTime.parse("2026-04-01T08:01:00Z")
                )),
                new ResponsePagination(1, 10, 1, 1, false)
        );

        when(notificationService.searchEmails(null)).thenReturn(expected);

        ResponseEntity<ApiResponse<EmailSearchData>> response = controller.searchEmails(null);

        verify(notificationService).searchEmails(null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Search emails success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void updateEmail_shouldDelegateAndWrapResponse() {
        UUID emailId = UUID.fromString("55555555-5555-5555-5555-555555555555");
        UpdateEmailRequest request = new UpdateEmailRequest(EmailStatus.SENT, null);
        EmailRecord expected = new EmailRecord(
                emailId,
                "user@example.com",
                "Welcome",
                "REGISTRATION",
                Map.of("name", "Thanh"),
                UUID.fromString("66666666-6666-6666-6666-666666666666"),
                "{\"subject\":\"Welcome\"}",
                1,
                EmailStatus.SENT,
                null,
                UUID.fromString("77777777-7777-7777-7777-777777777777"),
                OffsetDateTime.parse("2026-04-01T08:00:00Z"),
                OffsetDateTime.parse("2026-04-01T08:01:00Z")
        );

        when(notificationService.updateEmail(emailId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<EmailRecord>> response = controller.updateEmail(emailId, request);

        verify(notificationService).updateEmail(emailId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Update email success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }
}
