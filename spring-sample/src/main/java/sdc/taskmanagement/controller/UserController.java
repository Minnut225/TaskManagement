package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.constant.OpenApiDocConstants;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.dto.user.*;
import sdc.taskmanagement.service.UserService;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;


@RestController
@RequestMapping(ApiPaths.USER)
@RequiredArgsConstructor
@Tag(name = "Users", description = "User management APIs")
@SecurityRequirement(name = OpenApiDocConstants.SECURITY_SCHEME_BEARER)
public class UserController {

    private final UserService userService;

    @PostMapping(ApiPaths.SEARCH)
    @Operation(summary = "Search users", description = "Search users with filter and pagination")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get users success")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = OpenApiDocConstants.RESPONSE_BAD_REQUEST)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", ref = OpenApiDocConstants.RESPONSE_UNAUTHORIZED)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", ref = OpenApiDocConstants.RESPONSE_VALIDATION_ERROR)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", ref = OpenApiDocConstants.RESPONSE_INTERNAL_SERVER_ERROR)
    public ResponseEntity<ApiResponse<UserSearchResponse>> search(
            @SchemaValidated(schemaPath = "schemas/user/search-user-request.schema.json", objectName = "userSearchRequest")
            @RequestBody UserSearchRequest request
    ) {
        UserSearchResponse response = userService.search(request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get users success")
        );
    }

    /**
     * <PRE>
     * 1.Function name: getUserById
     * 2.The outline: Handle request to get user detail by user id.
     * </PRE>
     *
     * @param userId ID of the user to retrieve
     * @return response entity containing user detail without password
     */
    @GetMapping(ApiPaths.USER_BY_ID)
    @Operation(summary = "Get user by id", description = "Get user detail by user id")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Get user success")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", ref = OpenApiDocConstants.RESPONSE_UNAUTHORIZED)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", ref = OpenApiDocConstants.RESPONSE_NOT_FOUND)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", ref = OpenApiDocConstants.RESPONSE_INTERNAL_SERVER_ERROR)
    public ResponseEntity<ApiResponse<UserDetailResponse>> getUserById(@PathVariable UUID userId) {
        UserDetailResponse response = userService.getUserById(userId);
        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Get user success")
        );
    }

    @PutMapping(ApiPaths.USER_BY_ID)
    @Operation(summary = "Update user", description = "Update user profile by user id")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Update user success")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = OpenApiDocConstants.RESPONSE_BAD_REQUEST)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", ref = OpenApiDocConstants.RESPONSE_UNAUTHORIZED)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", ref = OpenApiDocConstants.RESPONSE_FORBIDDEN)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", ref = OpenApiDocConstants.RESPONSE_NOT_FOUND)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", ref = OpenApiDocConstants.RESPONSE_CONFLICT)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", ref = OpenApiDocConstants.RESPONSE_VALIDATION_ERROR)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", ref = OpenApiDocConstants.RESPONSE_INTERNAL_SERVER_ERROR)
    public ResponseEntity<ApiResponse<UpdateUserResponse>> updateUser(
            @PathVariable UUID userId,
            @SchemaValidated(schemaPath = "schemas/user/update-user-request.schema.json", objectName = "updateUserRequest")
            @RequestBody UpdateUserRequest request
    ) {
        UpdateUserResponse response = userService.updateUser(userId, request);
        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Update user success")
        );
    }

    @PostMapping(value = ApiPaths.IMPORT, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Import users", description = "Import users from uploaded file")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Import completed")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = OpenApiDocConstants.RESPONSE_BAD_REQUEST)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", ref = OpenApiDocConstants.RESPONSE_UNAUTHORIZED)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", ref = OpenApiDocConstants.RESPONSE_INTERNAL_SERVER_ERROR)
    public ResponseEntity<ApiResponse<ImportUserResponse>> importUsers(
            @RequestPart("file") MultipartFile file
    ) {
        ImportUserResponse response = userService.importUsers(file);
        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Import completed")
        );
    }
}
