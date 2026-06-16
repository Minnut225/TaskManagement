package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.common.swagger.PatchApiResponses;
import sdc.taskmanagement.dto.comment.CommentRequest;
import sdc.taskmanagement.dto.comment.CommentResponse;
import sdc.taskmanagement.service.CommentService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.COMMENTS)
@RequiredArgsConstructor
@Tag(name = "Comments", description = "APIs for managing comments")
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "Update comment", description = "Update a comment by ID")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Update comment success")
    @PatchApiResponses
    @PutMapping(ApiPaths.COMMENT_BY_ID)
    public ResponseEntity<ApiResponse<CommentResponse>> updateComment(
            @PathVariable UUID commentId,
            @SchemaValidated(schemaPath = "schemas/comment/comment-update-request.schema.json", objectName = "commentRequest")
            @RequestBody CommentRequest request
    ) {
        CommentResponse response = commentService.updateComment(commentId, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Update comment success")
        );
    }

}
