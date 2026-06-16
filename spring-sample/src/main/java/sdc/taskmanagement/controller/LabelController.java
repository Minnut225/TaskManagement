package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.constant.OpenApiDocConstants;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.common.swagger.*;
import sdc.taskmanagement.dto.label.LabelCreateRequest;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.label.LabelUpdateRequest;
import sdc.taskmanagement.service.LabelService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for label-related endpoints.
 * @version 1.0
 * @author Thanh
 */
@RestController
@Tag(name = "Labels", description = "Label management APIs")
@SecurityRequirement(name = OpenApiDocConstants.SECURITY_SCHEME_BEARER)
@RequiredArgsConstructor
public class LabelController {

    private final LabelService labelService;

    /**
     * <PRE>
     * 1.Function name:
     *    createLabel
     *
     * 2.The outline:
     *         Create label in project.
     *
     * 3.Function explanation:
     *         Validate request body, call service, then return standardized response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request create label request payload
     * @return response entity with label data
     * @exception sdc.taskmanagement.common.exception.BusinessException when create-label validation or business rules fail
     */
    @Operation(summary = "Create label", description = "Create a new label in the specified project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Create label success")
    @PostApiResponses
    @PostMapping(ApiPaths.PROJECTS + ApiPaths.PROJECT_LABELS)
    public ResponseEntity<ApiResponse<LabelData>> createLabel(
            @PathVariable UUID projectId,
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/label/label-create-request.schema.json", objectName = "labelCreateRequest")
            LabelCreateRequest request
    ) {
        LabelData data = labelService.createLabel(projectId, request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Create label success"));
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
     *         Delegate delete operation to service and return standardized response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param labelId target label id
     * @return response entity without data
     * @exception sdc.taskmanagement.common.exception.BusinessException when label is not found or cannot be removed
     */
    @Operation(summary = "Remove label", description = "Remove an existing label by id")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Remove label success")
    @DeleteApiResponses
    @DeleteMapping(ApiPaths.LABELS + ApiPaths.LABEL_BY_ID)
    public ResponseEntity<ApiResponse<Void>> removeLabel(@PathVariable UUID labelId) {
        labelService.removeLabel(labelId);
        return ResponseEntity.ok(ResponseBuilder.success(null, "Remove label success"));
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
     *         Validate request body, call service, then return standardized response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param labelId target label id
     * @param request update label request payload
     * @return response entity with updated label data
     * @exception sdc.taskmanagement.common.exception.BusinessException when update-label validation fails or label cannot be updated
     */
    @Operation(summary = "Update label", description = "Update label metadata such as name and color code")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Update label success")
    @PutApiResponses
    @PutMapping(ApiPaths.LABELS + ApiPaths.LABEL_BY_ID)
    public ResponseEntity<ApiResponse<LabelData>> updateLabel(
            @PathVariable UUID labelId,
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/label/label-update-request.schema.json", objectName = "labelUpdateRequest")
            LabelUpdateRequest request
    ) {
        LabelData data = labelService.updateLabel(labelId, request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Update label success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    getLabels
     *
     * 2.The outline:
     *         Get labels by project id.
     *
     * 3.Function explanation:
     *         Delegate to service and return standardized response.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @return response entity with labels data
     * @exception sdc.taskmanagement.common.exception.BusinessException when project is not found or labels cannot be loaded
     */
    @Operation(summary = "Get labels", description = "Retrieve all labels for the specified project")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get labels success")
    @GetApiResponses
    @GetMapping(ApiPaths.PROJECTS + ApiPaths.PROJECT_LABELS)
    public ResponseEntity<ApiResponse<List<LabelData>>> getLabels(@PathVariable UUID projectId) {
        List<LabelData> data = labelService.getLabels(projectId);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Get labels success"));
    }
}

