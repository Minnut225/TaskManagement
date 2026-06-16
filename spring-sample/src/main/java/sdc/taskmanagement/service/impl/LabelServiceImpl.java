package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.label.LabelCreateRequest;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.label.LabelUpdateRequest;
import sdc.taskmanagement.entity.Label;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.enums.LabelErrorCode;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.repository.LabelRepository;
import sdc.taskmanagement.service.LabelService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Implementation for label service operations.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class LabelServiceImpl implements LabelService {

    private final LabelRepository labelRepository;
    private final ProjectAccessValidator projectAccessValidator;

    /**
     * <PRE>
     * 1.Function name:
     *    createLabel
     *
     * 2.The outline:
     *         Create a label in project.
     *
     * 3.Function explanation:
     *         Validate project and permission, check duplicate name, persist label, then map response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request create request
     * @return created label payload
     * @exception BusinessException when project is not found, access is denied, or name is duplicated
     */
    @Override
    @Transactional
    public LabelData createLabel(UUID projectId, LabelCreateRequest request) {
        Project project = projectAccessValidator.getProjectOrThrow(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND);
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);

        String name = normalizeName(request.name());
        if (labelRepository.existsByProject_IdAndNameIgnoreCase(projectId, name)) {
            throw new BusinessException(LabelErrorCode.LABEL_DUPLICATE_NAME);
        }

        Label label = new Label();
        label.setProject(project);
        label.setName(name);
        label.setColorCode(request.colorCode());
        label.setCreatedAt(OffsetDateTime.now());

        Label saved = labelRepository.saveAndFlush(label);
        return mapLabel(saved);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    removeLabel
     *
     * 2.The outline:
     *         Remove label by id.
     *
     * 3.Function explanation:
     *         Load label, verify permission by label's project, then delete.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param labelId target label id
     * @exception BusinessException when label is not found or access is denied
     */
    @Override
    @Transactional
    public void removeLabel(UUID labelId) {
        Label label = labelRepository.findById(labelId)
                .orElseThrow(() -> new BusinessException(LabelErrorCode.LABEL_NOT_FOUND));

        projectAccessValidator.verifyProjectManagerOrAdminAccess(label.getProject().getId(), LabelErrorCode.LABEL_ACCESS_DENIED);
        labelRepository.delete(label);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    updateLabel
     *
     * 2.The outline:
     *         Update label by id.
     *
     * 3.Function explanation:
     *         Load label, verify access, apply request fields, validate duplicate name, and persist changes.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param labelId target label id
     * @param request update request
     * @return updated label payload
     * @exception BusinessException when label is not found, update body is invalid, access is denied, or name is duplicated
     */
    @Override
    @Transactional
    public LabelData updateLabel(UUID labelId, LabelUpdateRequest request) {
        Label label = labelRepository.findById(labelId)
                .orElseThrow(() -> new BusinessException(LabelErrorCode.LABEL_NOT_FOUND));

        UUID projectId = label.getProject().getId();
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);

        boolean hasName = request.name() != null;
        boolean hasColorCode = request.colorCode() != null;
        if (!hasName && !hasColorCode) {
            throw new BusinessException(LabelErrorCode.LABEL_INVALID_INPUT);
        }

        if (hasName) {
            String name = normalizeName(request.name());
            if (labelRepository.existsByProject_IdAndNameIgnoreCaseAndIdNot(projectId, name, labelId)) {
                throw new BusinessException(LabelErrorCode.LABEL_DUPLICATE_NAME);
            }
            label.setName(name);
        }

        if (hasColorCode) {
            label.setColorCode(request.colorCode());
        }

        Label saved = labelRepository.saveAndFlush(label);
        return mapLabel(saved);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    getLabels
     *
     * 2.The outline:
     *         Get labels by project.
     *
     * 3.Function explanation:
     *         Validate project and permission, query labels, then map response list.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @return labels payload
     * @exception BusinessException when project is not found or access is denied
     */
    @Override
    public List<LabelData> getLabels(UUID projectId) {
        projectAccessValidator.ensureProjectExists(projectId, LabelErrorCode.LABEL_PROJECT_NOT_FOUND);
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, LabelErrorCode.LABEL_ACCESS_DENIED);

        return labelRepository.findAllByProject_IdOrderByCreatedAtAsc(projectId)
                .stream()
                .map(this::mapLabel)
                .toList();
    }


    private String normalizeName(String name) {
        if (!StringUtils.hasText(name)) {
            throw new BusinessException(LabelErrorCode.LABEL_INVALID_INPUT);
        }
        return name.trim();
    }

    private LabelData mapLabel(Label label) {
        return new LabelData(
                label.getId() != null ? label.getId() : null,
                label.getName(),
                label.getColorCode(),
                label.getCreatedAt() != null ? label.getCreatedAt() : null
        );
    }
}
