package sdc.taskmanagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.aop.SchemaValidated;
import sdc.taskmanagement.common.constant.ApiPaths;
import sdc.taskmanagement.common.constant.OpenApiDocConstants;
import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.ResponseBuilder;
import sdc.taskmanagement.dto.auth.*;
import sdc.taskmanagement.service.AuthService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(ApiPaths.AUTH)
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Authentication and account endpoints")
public class AuthController {

    private final AuthService authService;

    @PostMapping(ApiPaths.LOGIN)
    @Operation(summary = "Login", description = "Authenticate user and return JWT tokens")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Login success")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = OpenApiDocConstants.RESPONSE_BAD_REQUEST)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", ref = OpenApiDocConstants.RESPONSE_VALIDATION_ERROR)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", ref = OpenApiDocConstants.RESPONSE_INTERNAL_SERVER_ERROR)
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @SchemaValidated(schemaPath = "schemas/auth/login-request.schema.json", objectName = "loginRequest")
            @RequestBody LoginRequest request
    ) {
        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Login success")
        );
    }

    @PostMapping(ApiPaths.REGISTER)
    @Operation(summary = "Register", description = "Register a new account")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Register success")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = OpenApiDocConstants.RESPONSE_BAD_REQUEST)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", ref = OpenApiDocConstants.RESPONSE_CONFLICT)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", ref = OpenApiDocConstants.RESPONSE_VALIDATION_ERROR)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", ref = OpenApiDocConstants.RESPONSE_INTERNAL_SERVER_ERROR)
    public ResponseEntity<ApiResponse<AuthUserDTO>> register(
            @SchemaValidated(schemaPath = "schemas/auth/register-request.schema.json", objectName = "registerRequest")
            @RequestBody RegisterRequest request
    ) {
        AuthUserDTO response = authService.register(request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Register success")
        );
    }

    @PostMapping(ApiPaths.CHANGE_PASSWORD)
    @Operation(summary = "Change password", description = "Change password for the currently authenticated user")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Password changed successfully")
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", ref = OpenApiDocConstants.RESPONSE_BAD_REQUEST)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", ref = OpenApiDocConstants.RESPONSE_UNAUTHORIZED)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", ref = OpenApiDocConstants.RESPONSE_NOT_FOUND)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", ref = OpenApiDocConstants.RESPONSE_VALIDATION_ERROR)
    @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "500", ref = OpenApiDocConstants.RESPONSE_INTERNAL_SERVER_ERROR)

    public ResponseEntity<ApiResponse<Object>> changePassword(
            Authentication authentication,
            @SchemaValidated(schemaPath = "schemas/auth/change-password-request.schema.json", objectName = "changePasswordRequest")
            @RequestBody ChangePasswordRequest request) {

        String username = authentication.getName();
        authService.changePassword(username, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(null, "Password changed successfully")
        );
    }

    @PostMapping(ApiPaths.REFRESH)
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(
            @RequestBody RefreshTokenRequest request
    ) {
        AuthResponse response = authService.refresh(request);
        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Refresh token success")
        );
    }

    @PostMapping(ApiPaths.LOGOUT)
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestHeader("Authorization") String authorizationHeader
    ) {
        authService.logout(authorizationHeader);
        return ResponseEntity.ok(
                ResponseBuilder.success(null, "Logout success")
        );
    }

}
