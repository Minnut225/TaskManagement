package sdc.taskmanagement.service;

import java.util.List;
import java.util.UUID;

import sdc.taskmanagement.dto.label.LabelCreateRequest;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.label.LabelUpdateRequest;

/**
 * Service contract for label APIs.
 * @version 1.0
 * @author Thanh
 */
public interface LabelService {

    /**
     * <PRE>
     * 1.Function name:
     *    createLabel
     *
     * 2.The outline:
     *         Create a label in project.
     *
     * 3.Function explanation:
     *         Receive project id and request then delegate to implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request create request
     * @return created label payload
     */
    LabelData createLabel(UUID projectId, LabelCreateRequest request);

    /**
     * <PRE>
     * 1.Function name:
     *    removeLabel
     *
     * 2.The outline:
     *         Remove label by id.
     *
     * 3.Function explanation:
     *         Receive label id then delegate to implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param labelId target label id
     */
    void removeLabel(UUID labelId);

    /**
     * <PRE>
     * 1.Function name:
     *    updateLabel
     *
     * 2.The outline:
     *         Update label by id.
     *
     * 3.Function explanation:
     *         Receive label id and request then delegate to implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param labelId target label id
     * @param request update request
     * @return updated label payload
     */
    LabelData updateLabel(UUID labelId, LabelUpdateRequest request);

    /**
     * <PRE>
     * 1.Function name:
     *    getLabels
     *
     * 2.The outline:
     *         Get labels by project.
     *
     * 3.Function explanation:
     *         Receive project id and return label list from implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @return labels payload
     */
    List<LabelData> getLabels(UUID projectId);
}

