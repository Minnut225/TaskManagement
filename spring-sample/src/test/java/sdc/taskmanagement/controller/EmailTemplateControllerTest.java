package sdc.taskmanagement.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.dto.template.EmailTemplateSearchData;
import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.service.EmailTemplateQueryService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailTemplateControllerTest {

    @Mock
    private EmailTemplateQueryService emailTemplateQueryService;

    @InjectMocks
    private EmailTemplateController controller;

    @Test
    void searchEmailTemplates_shouldDelegateAndWrapResponse() {
        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                "release",
                new EmailTemplateSearchRequest.Filter(
                        EmailType.SYSTEM_ANNOUNCEMENT,
                        Boolean.TRUE,
                        2,
                        OffsetDateTime.parse("2026-04-01T08:00:00Z"),
                        OffsetDateTime.parse("2026-04-02T08:00:00Z"),
                        null,
                        null
                ),
                new RequestPagination(2, 5),
                new Sort("createdAt", "DESC")
        );
        EmailTemplateSearchData expected = new EmailTemplateSearchData(
                List.of(new EmailTemplateSearchData.Item(
                        UUID.fromString("11111111-1111-1111-1111-111111111111"),
                        2,
                        EmailType.SYSTEM_ANNOUNCEMENT,
                        "Release notes",
                        "<p>Release notes</p>",
                        Boolean.TRUE,
                        OffsetDateTime.parse("2026-04-01T08:00:00Z"),
                        OffsetDateTime.parse("2026-04-02T08:00:00Z")
                )),
                new ResponsePagination(2, 5, 1, 1, false)
        );

        when(emailTemplateQueryService.searchEmailTemplates(request)).thenReturn(expected);

        ResponseEntity<ApiResponse<EmailTemplateSearchData>> response = controller.searchEmailTemplates(request);

        verify(emailTemplateQueryService).searchEmailTemplates(request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Search email templates success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void searchEmailTemplates_shouldAllowNullRequest() {
        EmailTemplateSearchData expected = new EmailTemplateSearchData(
                List.of(),
                new ResponsePagination(1, 10, 0, 0, false)
        );

        when(emailTemplateQueryService.searchEmailTemplates(null)).thenReturn(expected);

        ResponseEntity<ApiResponse<EmailTemplateSearchData>> response = controller.searchEmailTemplates(null);

        verify(emailTemplateQueryService).searchEmailTemplates(null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getData()).isSameAs(expected);
    }
}
