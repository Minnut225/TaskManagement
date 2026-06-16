package sdc.taskmanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.mockito.Mockito;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;

import org.springframework.security.core.Authentication;

import org.springframework.test.web.servlet.MockMvc;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.AuthErrorCode;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.common.security.JwtService;
import sdc.taskmanagement.common.validation.JsonSchemaValidator;
import sdc.taskmanagement.dto.auth.*;
import sdc.taskmanagement.service.AuthService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(sdc.taskmanagement.controller.AuthController.class)
@Import({JsonSchemaValidator.class})
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void login_success() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("user");
        request.setPassword("123");

        AuthResponse mockResponse = new AuthResponse();
        mockResponse.setAccessToken("token");

        Mockito.when(authService.login(Mockito.any()))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Login success"))
                .andExpect(jsonPath("$.data.accessToken").value("token"));
    }

    @Test
    void register_success() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("user");

        AuthUserDTO mockResponse = new AuthUserDTO();
        mockResponse.setUsername("user");

        Mockito.when(authService.register(Mockito.any()))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Register success"))
                .andExpect(jsonPath("$.data.username").value("user"));
    }

    @Test
    void changePassword_success() throws Exception {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("old");
        request.setNewPassword("new");

        Authentication authentication = Mockito.mock(Authentication.class);
        Mockito.when(authentication.getName()).thenReturn("user");

        mockMvc.perform(post("/api/v1/auth/change-password")
                        .principal(authentication)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password changed successfully"));
    }

    @Test
    void register_conflict() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("user");

        Mockito.when(authService.register(Mockito.any()))
                .thenThrow(new BusinessException(UserErrorCode.USERNAME_EXISTS));

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void refreshToken_success() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("refresh-token");

        AuthResponse response = new AuthResponse();
        response.setAccessToken("access");
        response.setRefreshToken("refresh");

        Mockito.when(authService.refresh(Mockito.any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Refresh token success"))
                .andExpect(jsonPath("$.data.accessToken").value("access"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh"));
    }

    @Test
    void refreshToken_invalidToken() throws Exception {
        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("invalid");

        Mockito.when(authService.refresh(Mockito.any()))
                .thenThrow(new BusinessException(AuthErrorCode.AUTH_INVALID_TOKEN));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logout_success() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logout success"));

        Mockito.verify(authService)
                .logout("Bearer token");
    }

    @Test
    void logout_invalidToken() throws Exception {
        Mockito.doThrow(new BusinessException(AuthErrorCode.AUTH_INVALID_TOKEN))
                .when(authService)
                .logout(Mockito.any());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
    }
}
