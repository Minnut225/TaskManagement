package sdc.taskmanagement.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.dto.label.LabelCreateRequest;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.label.LabelUpdateRequest;
import sdc.taskmanagement.service.LabelService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LabelControllerTest {

    @Mock
    private LabelService labelService;

    @InjectMocks
    private LabelController controller;

    @Test
    void createLabel_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        LabelCreateRequest request = new LabelCreateRequest("Bug", "#FF0000");
        LabelData expected = LabelData.builder()
                .id(UUID.fromString("33333333-3333-3333-3333-333333333333"))
                .name("Bug")
                .colorCode("#FF0000")
                .createdAt(OffsetDateTime.parse("2026-04-01T08:00:00Z"))
                .build();

        when(labelService.createLabel(projectId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<LabelData>> response = controller.createLabel(projectId, request);

        verify(labelService).createLabel(projectId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Create label success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void removeLabel_shouldDelegateAndReturnSuccessMessage() {
        UUID labelId = UUID.fromString("44444444-4444-4444-4444-444444444444");

        ResponseEntity<ApiResponse<Void>> response = controller.removeLabel(labelId);

        verify(labelService).removeLabel(labelId);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Remove label success");
        assertThat(response.getBody().getData()).isNull();
    }

    @Test
    void updateLabel_shouldDelegateAndWrapResponse() {
        UUID labelId = UUID.fromString("55555555-5555-5555-5555-555555555555");
        LabelUpdateRequest request = new LabelUpdateRequest("Feature", "#00AAFF");
        LabelData expected = LabelData.builder()
                .id(labelId)
                .name("Feature")
                .colorCode("#00AAFF")
                .createdAt(OffsetDateTime.parse("2026-04-01T08:00:00Z"))
                .build();

        when(labelService.updateLabel(labelId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<LabelData>> response = controller.updateLabel(labelId, request);

        verify(labelService).updateLabel(labelId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Update label success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void getLabels_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("66666666-6666-6666-6666-666666666666");
        List<LabelData> expected = List.of(
                LabelData.builder()
                        .id(UUID.fromString("77777777-7777-7777-7777-777777777777"))
                        .name("Bug")
                        .colorCode("#FF0000")
                        .createdAt(OffsetDateTime.parse("2026-04-01T08:00:00Z"))
                        .build(),
                LabelData.builder()
                        .id(UUID.fromString("88888888-8888-8888-8888-888888888888"))
                        .name("Feature")
                        .colorCode("#00AAFF")
                        .createdAt(OffsetDateTime.parse("2026-04-02T08:00:00Z"))
                        .build()
        );

        when(labelService.getLabels(projectId)).thenReturn(expected);

        ResponseEntity<ApiResponse<List<LabelData>>> response = controller.getLabels(projectId);

        verify(labelService).getLabels(projectId);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Get labels success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }
}
