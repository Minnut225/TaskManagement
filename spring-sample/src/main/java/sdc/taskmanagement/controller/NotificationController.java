package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.common.swagger.GetApiResponses;
import sdc.taskmanagement.common.swagger.PostApiResponses;
import sdc.taskmanagement.common.swagger.PutApiResponses;
import sdc.taskmanagement.dto.email_log.EmailRecord;
import sdc.taskmanagement.dto.email_log.EmailSearchData;
import sdc.taskmanagement.dto.email_log.EmailSearchRequest;
import sdc.taskmanagement.dto.email_log.UpdateEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailRequest;
import sdc.taskmanagement.dto.notification.SendEmailResponse;
import sdc.taskmanagement.service.NotificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST controller for notification and email-log APIs.
 * @version 1.0
 * @author Thanh
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ApiPaths.EMAILS)
@Tag(name = "Notifications", description = "Notification email APIs")
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * <PRE>
     * 1.Function name:
     *    sendEmail
     *
     * 2.The outline:
     *         Send notification email batch.
     *
     * 3.Function explanation:
     *         Validate send request against schema and delegate to notification service.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request send email request payload
     * @return send result payload
     */
    @PostMapping(ApiPaths.EMAIL_SEND)
    @Operation(summary = "Send email", description = "Send notification emails by email type and payload")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Send emails success")
    @PostApiResponses
    public ResponseEntity<ApiResponse<SendEmailResponse>> sendEmail(
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/email_log/send-emails-request.schema.json", objectName = "sendEmailRequest")
            SendEmailRequest request
    ) {
        SendEmailResponse data = notificationService.sendEmail(request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Send emails success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    searchEmails
     *
     * 2.The outline:
     *         Search notification email logs.
     *
     * 3.Function explanation:
     *         Validate search body and return paged email log records.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request email search request
     * @return email search result
     */
    @PostMapping(ApiPaths.SEARCH)
    @Operation(summary = "Search emails", description = "Search notification email logs")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Search emails success")
    @GetApiResponses
    public ResponseEntity<ApiResponse<EmailSearchData>> searchEmails(
            @RequestBody(required = false)
            @SchemaValidated(schemaPath = "schemas/email_log/search-emails-request.schema.json", objectName = "emailSearchRequest")
            EmailSearchRequest request
    ) {
        EmailSearchData data = notificationService.searchEmails(request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Search emails success"));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    updateEmail
     *
     * 2.The outline:
     *         Update one email log status and error message.
     *
     * 3.Function explanation:
     *         Validate update body and delegate to notification service for persistence.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param emailId email log id
     * @param request email update request
     * @return updated email record
     */
    @PutMapping(ApiPaths.EMAIL_BY_ID)
    @Operation(summary = "Update email", description = "Update email log status/error")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Update email success")
    @PutApiResponses
    public ResponseEntity<ApiResponse<EmailRecord>> updateEmail(
            @PathVariable UUID emailId,
            @RequestBody
            @SchemaValidated(schemaPath = "schemas/email_log/update-email-request.schema.json", objectName = "updateEmailRequest")
            UpdateEmailRequest request
    ) {
        EmailRecord data = notificationService.updateEmail(emailId, request);
        return ResponseEntity.ok(ResponseBuilder.success(data, "Update email success"));
    }
}

