package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.common.swagger.GetApiResponses;
import sdc.taskmanagement.dto.template.EmailTemplateSearchData;
import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;
import sdc.taskmanagement.service.EmailTemplateQueryService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for admin email template search APIs.
 * @version 1.0
 * @author Thanh
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiPaths.EMAIL_TEMPLATES)
@Tag(name = "Email Templates", description = "Admin email template APIs")
public class EmailTemplateController {

    private final EmailTemplateQueryService emailTemplateQueryService;

    /**
     * <PRE>
     * 1.Function name:
     *    searchEmailTemplates
     *
     * 2.The outline:
     *         Handle email template search API request and return standardized response.
     *
     * 3.Function explanation:
     *         - Validate request body by JSON schema validator.
     *         - Delegate searching logic to email template query service.
     *         - Wrap search data by ApiResponse and return HTTP 200.
     *
     * 4.Remark:
     *         Request body can be empty.
     *
     * </PRE>
     * @param request email template search request body
     * @return response entity containing email template search data
     */
    @PostMapping(ApiPaths.SEARCH)
    @Operation(summary = "Search email templates", description = "Search email templates with filter, pagination, and sorting")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Search email templates success")
    @GetApiResponses
    public ResponseEntity<ApiResponse<EmailTemplateSearchData>> searchEmailTemplates(
            @RequestBody(required = false)
            @SchemaValidated(schemaPath = "schemas/email_template/search-email-templates-request.schema.json", objectName = "emailTemplateSearchRequest")
            EmailTemplateSearchRequest request
    ) {
        EmailTemplateSearchData data = emailTemplateQueryService.searchEmailTemplates(request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Search email templates success"));
    }
}