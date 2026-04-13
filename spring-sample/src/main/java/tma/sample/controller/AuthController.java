package tma.sample.controller;

import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import tma.sample.common.response.ApiResponse;
import tma.sample.common.response.ResponseBuilder;
import tma.sample.dto.auth.*;
import tma.sample.service.auth.AuthService;
import tma.sample.common.constant.ApiPaths;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping(ApiPaths.AUTH)
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // ===== LOGIN =====
    @PostMapping(ApiPaths.LOGIN)
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @RequestBody LoginRequest request
    ) {
        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Login success")
        );
    }

    // ===== REGISTER =====
    @PostMapping(ApiPaths.REGISTER)
    public ResponseEntity<ApiResponse<AuthUserDTO>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        AuthUserDTO response = authService.register(request);

        return ResponseEntity.ok(
                ResponseBuilder.success(response, "Register success")
        );
    }

    // ===== CHANGE PASSWORD =====
    @PostMapping(ApiPaths.CHANGE_PASSWORD)
    public ResponseEntity<ApiResponse<Object>> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request) {

        String username = authentication.getName();
        authService.changePassword(username, request);

        return ResponseEntity.ok(
                ResponseBuilder.success(null, "Password changed successfully")
        );
    }
//
//    // ===== REFRESH TOKEN =====
//    @PostMapping(ApiPaths.REFRESH)
//    public ResponseEntity<AuthResponse> refreshToken(
//            @RequestBody String refreshToken
//    ) {
//        return ResponseEntity.ok(authService.refreshToken(refreshToken));
//    }
//
//    // ===== LOGOUT =====
//    @PostMapping(ApiPaths.LOGOUT)
//    public ResponseEntity<Void> logout(
//            @RequestHeader("Authorization") String authorizationHeader
//    ) {
//        authService.logout(authorizationHeader);
//        return ResponseEntity.noContent().build();
//    }

}