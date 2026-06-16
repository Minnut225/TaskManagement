package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.label.LabelCreateRequest;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.label.LabelUpdateRequest;
import sdc.taskmanagement.entity.Label;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.enums.LabelErrorCode;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.repository.LabelRepository;
import sdc.taskmanagement.service.impl.LabelServiceImpl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LabelServiceImplTest {

    @InjectMocks
    private LabelServiceImpl labelService;

    @Mock
    private LabelRepository labelRepository;

    @Mock
    private ProjectAccessValidator projectAccessValidator;

    @Test
    void createLabel_success_shouldTrimNameAndPersistLabel() {
        UUID projectId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-04-20T10:15:30Z");
        Project project = buildProject(projectId);
        LabelCreateRequest request = new LabelCreateRequest("  Bug  ", "#FF0000");

        when(projectAccessValidator.getProjectOrThrow(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND))
                .thenReturn(project);
        when(labelRepository.existsByProject_IdAndNameIgnoreCase(projectId, "Bug"))
                .thenReturn(false);
        when(labelRepository.saveAndFlush(any(Label.class)))
                .thenAnswer(invocation -> applyGeneratedLabelMetadata(invocation.getArgument(0), labelId, createdAt));

        LabelData response = labelService.createLabel(projectId, request);

        ArgumentCaptor<Label> labelCaptor = ArgumentCaptor.forClass(Label.class);
        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);
        verify(labelRepository).saveAndFlush(labelCaptor.capture());
        verify(labelRepository).existsByProject_IdAndNameIgnoreCase(projectId, "Bug");

        Label savedLabel = labelCaptor.getValue();
        assertSame(project, savedLabel.getProject());
        assertEquals("Bug", savedLabel.getName());
        assertEquals("#FF0000", savedLabel.getColorCode());
        assertEquals(labelId, response.id());
        assertEquals("Bug", response.name());
        assertEquals("#FF0000", response.colorCode());
        assertEquals(createdAt, response.createdAt());
    }

    @Test
    void createLabel_projectNotFound_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();
        LabelCreateRequest request = new LabelCreateRequest("Bug", "#FF0000");

        when(projectAccessValidator.getProjectOrThrow(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND))
                .thenThrow(new BusinessException(LabelErrorCode.LABEL_PROJECT_NOT_FOUND));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.createLabel(projectId, request));

        assertEquals(LabelErrorCode.LABEL_PROJECT_NOT_FOUND, exception.getErrorCode());
        verifyNoInteractions(labelRepository);
        verify(projectAccessValidator, never()).verifyProjectManagerOrAdminAccess(any(), any());
    }

    @Test
    void createLabel_accessDenied_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();
        Project project = buildProject(projectId);
        LabelCreateRequest request = new LabelCreateRequest("Bug", "#FF0000");

        when(projectAccessValidator.getProjectOrThrow(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND))
                .thenReturn(project);
        doThrow(new BusinessException(LabelErrorCode.LABEL_ACCESS_DENIED))
                .when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.createLabel(projectId, request));

        assertEquals(LabelErrorCode.LABEL_ACCESS_DENIED, exception.getErrorCode());
        verifyNoInteractions(labelRepository);
    }

    @Test
    void createLabel_duplicateName_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();
        Project project = buildProject(projectId);
        LabelCreateRequest request = new LabelCreateRequest("  Bug  ", "#FF0000");

        when(projectAccessValidator.getProjectOrThrow(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND))
                .thenReturn(project);
        when(labelRepository.existsByProject_IdAndNameIgnoreCase(projectId, "Bug"))
                .thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.createLabel(projectId, request));

        assertEquals(LabelErrorCode.LABEL_DUPLICATE_NAME, exception.getErrorCode());
        verify(labelRepository).existsByProject_IdAndNameIgnoreCase(projectId, "Bug");
        verify(labelRepository, never()).saveAndFlush(any(Label.class));
    }

    @Test
    void createLabel_invalidName_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();
        Project project = buildProject(projectId);
        LabelCreateRequest request = new LabelCreateRequest("   ", "#FF0000");

        when(projectAccessValidator.getProjectOrThrow(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND))
                .thenReturn(project);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.createLabel(projectId, request));

        assertEquals(LabelErrorCode.LABEL_INVALID_INPUT, exception.getErrorCode());
        verifyNoInteractions(labelRepository);
    }

    @Test
    void removeLabel_success_shouldDeleteLabel() {
        UUID projectId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        Label label = buildLabel(labelId, buildProject(projectId), "Bug", "#FF0000", OffsetDateTime.parse("2026-04-20T10:15:30Z"));

        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));

        labelService.removeLabel(labelId);

        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);
        verify(labelRepository).delete(label);
    }

    @Test
    void removeLabel_notFound_shouldThrowBusinessException() {
        UUID labelId = UUID.randomUUID();

        when(labelRepository.findById(labelId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.removeLabel(labelId));

        assertEquals(LabelErrorCode.LABEL_NOT_FOUND, exception.getErrorCode());
        verifyNoInteractions(projectAccessValidator);
        verify(labelRepository, never()).delete(any(Label.class));
    }

    @Test
    void removeLabel_accessDenied_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        Label label = buildLabel(labelId, buildProject(projectId), "Bug", "#FF0000", OffsetDateTime.parse("2026-04-20T10:15:30Z"));

        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        doThrow(new BusinessException(LabelErrorCode.LABEL_ACCESS_DENIED))
                .when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.removeLabel(labelId));

        assertEquals(LabelErrorCode.LABEL_ACCESS_DENIED, exception.getErrorCode());
        verify(labelRepository, never()).delete(any(Label.class));
    }

    @Test
    void updateLabel_success_shouldUpdateNameOnly() {
        UUID projectId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-04-20T10:15:30Z");
        Project project = buildProject(projectId);
        Label label = buildLabel(labelId, project, "Old name", "#333333", createdAt);
        LabelUpdateRequest request = new LabelUpdateRequest("  Renamed  ", null);

        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(labelRepository.existsByProject_IdAndNameIgnoreCaseAndIdNot(projectId, "Renamed", labelId))
                .thenReturn(false);
        when(labelRepository.saveAndFlush(any(Label.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LabelData response = labelService.updateLabel(labelId, request);

        ArgumentCaptor<Label> labelCaptor = ArgumentCaptor.forClass(Label.class);
        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);
        verify(labelRepository).saveAndFlush(labelCaptor.capture());
        verify(labelRepository).existsByProject_IdAndNameIgnoreCaseAndIdNot(projectId, "Renamed", labelId);

        Label savedLabel = labelCaptor.getValue();
        assertEquals("Renamed", savedLabel.getName());
        assertEquals("#333333", savedLabel.getColorCode());
        assertEquals(labelId, response.id());
        assertEquals("Renamed", response.name());
        assertEquals("#333333", response.colorCode());
        assertEquals(createdAt, response.createdAt());
    }

    @Test
    void updateLabel_success_shouldUpdateColorOnly() {
        UUID projectId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-04-20T10:15:30Z");
        Project project = buildProject(projectId);
        Label label = buildLabel(labelId, project, "Old name", "#333333", createdAt);
        LabelUpdateRequest request = new LabelUpdateRequest(null, "#00FF00");

        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(labelRepository.saveAndFlush(any(Label.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LabelData response = labelService.updateLabel(labelId, request);

        ArgumentCaptor<Label> labelCaptor = ArgumentCaptor.forClass(Label.class);
        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);
        verify(labelRepository).saveAndFlush(labelCaptor.capture());
        verify(labelRepository, never()).existsByProject_IdAndNameIgnoreCaseAndIdNot(any(), anyString(), any());

        Label savedLabel = labelCaptor.getValue();
        assertEquals("Old name", savedLabel.getName());
        assertEquals("#00FF00", savedLabel.getColorCode());
        assertEquals(labelId, response.id());
        assertEquals("Old name", response.name());
        assertEquals("#00FF00", response.colorCode());
        assertEquals(createdAt, response.createdAt());
    }

    @Test
    void updateLabel_invalidInput_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        Label label = buildLabel(labelId, buildProject(projectId), "Old name", "#333333", OffsetDateTime.parse("2026-04-20T10:15:30Z"));
        LabelUpdateRequest request = new LabelUpdateRequest(null, null);

        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.updateLabel(labelId, request));

        assertEquals(LabelErrorCode.LABEL_INVALID_INPUT, exception.getErrorCode());
        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);
        verify(labelRepository, never()).saveAndFlush(any(Label.class));
    }

    @Test
    void updateLabel_duplicateName_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        Label label = buildLabel(labelId, buildProject(projectId), "Old name", "#333333", OffsetDateTime.parse("2026-04-20T10:15:30Z"));
        LabelUpdateRequest request = new LabelUpdateRequest("Renamed", null);

        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        when(labelRepository.existsByProject_IdAndNameIgnoreCaseAndIdNot(projectId, "Renamed", labelId))
                .thenReturn(true);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.updateLabel(labelId, request));

        assertEquals(LabelErrorCode.LABEL_DUPLICATE_NAME, exception.getErrorCode());
        verify(labelRepository).existsByProject_IdAndNameIgnoreCaseAndIdNot(projectId, "Renamed", labelId);
        verify(labelRepository, never()).saveAndFlush(any(Label.class));
    }

    @Test
    void updateLabel_notFound_shouldThrowBusinessException() {
        UUID labelId = UUID.randomUUID();
        LabelUpdateRequest request = new LabelUpdateRequest("Renamed", "#00FF00");

        when(labelRepository.findById(labelId)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.updateLabel(labelId, request));

        assertEquals(LabelErrorCode.LABEL_NOT_FOUND, exception.getErrorCode());
        verifyNoInteractions(projectAccessValidator);
        verify(labelRepository, never()).saveAndFlush(any(Label.class));
    }

    @Test
    void updateLabel_accessDenied_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        Label label = buildLabel(labelId, buildProject(projectId), "Old name", "#333333", OffsetDateTime.parse("2026-04-20T10:15:30Z"));
        LabelUpdateRequest request = new LabelUpdateRequest("Renamed", "#00FF00");

        when(labelRepository.findById(labelId)).thenReturn(Optional.of(label));
        doThrow(new BusinessException(LabelErrorCode.LABEL_ACCESS_DENIED))
                .when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.updateLabel(labelId, request));

        assertEquals(LabelErrorCode.LABEL_ACCESS_DENIED, exception.getErrorCode());
        verify(labelRepository, never()).saveAndFlush(any(Label.class));
    }

    @Test
    void getLabels_success_shouldMapLabelsAndPreserveOrder() {
        UUID projectId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-04-20T10:15:30Z");
        Project project = buildProject(projectId);
        Label firstLabel = buildLabel(UUID.randomUUID(), project, "Bug", "#FF0000", createdAt);
        Label secondLabel = buildLabel(null, project, "Idea", "#00FF00", null);

        when(labelRepository.findAllByProject_IdOrderByCreatedAtAsc(projectId))
                .thenReturn(List.of(firstLabel, secondLabel));

        List<LabelData> response = labelService.getLabels(projectId);

        verify(projectAccessValidator).ensureProjectExists(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND);
        verify(projectAccessValidator).verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);
        verify(labelRepository).findAllByProject_IdOrderByCreatedAtAsc(projectId);

        assertEquals(2, response.size());
        assertEquals(firstLabel.getId(), response.get(0).id());
        assertEquals("Bug", response.get(0).name());
        assertEquals("#FF0000", response.get(0).colorCode());
        assertEquals(createdAt, response.get(0).createdAt());
        assertNull(response.get(1).id());
        assertEquals("Idea", response.get(1).name());
        assertEquals("#00FF00", response.get(1).colorCode());
        assertNull(response.get(1).createdAt());
    }

    @Test
    void getLabels_projectNotFound_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();

        doThrow(new BusinessException(LabelErrorCode.LABEL_PROJECT_NOT_FOUND))
                .when(projectAccessValidator)
                .ensureProjectExists(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.getLabels(projectId));

        assertEquals(LabelErrorCode.LABEL_PROJECT_NOT_FOUND, exception.getErrorCode());
        verifyNoInteractions(labelRepository);
        verify(projectAccessValidator, never()).verifyProjectManagerOrAdminAccess(any(), any());
    }

    @Test
    void getLabels_accessDenied_shouldThrowBusinessException() {
        UUID projectId = UUID.randomUUID();

        doThrow(new BusinessException(LabelErrorCode.LABEL_ACCESS_DENIED))
                .when(projectAccessValidator)
                .verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> labelService.getLabels(projectId));

        assertEquals(LabelErrorCode.LABEL_ACCESS_DENIED, exception.getErrorCode());
        verifyNoInteractions(labelRepository);
    }

    private Project buildProject(UUID projectId) {
        Project project = new Project();
        project.setId(projectId);
        return project;
    }

    private Label buildLabel(UUID labelId, Project project, String name, String colorCode, OffsetDateTime createdAt) {
        Label label = new Label();
        label.setId(labelId);
        label.setProject(project);
        label.setName(name);
        label.setColorCode(colorCode);
        label.setCreatedAt(createdAt);
        return label;
    }

    private Label applyGeneratedLabelMetadata(Label label, UUID labelId, OffsetDateTime createdAt) {
        label.setId(labelId);
        label.setCreatedAt(createdAt);
        return label;
    }
}