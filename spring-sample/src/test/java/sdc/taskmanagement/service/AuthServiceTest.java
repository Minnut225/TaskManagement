package sdc.taskmanagement.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.JwtProperties;
import sdc.taskmanagement.common.security.JwtService;
import sdc.taskmanagement.dto.auth.*;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.enums.UserStatus;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.impl.AuthServiceImpl;
import sdc.taskmanagement.service.impl.RefreshTokenService;
import sdc.taskmanagement.service.impl.TokenBlacklistService;

import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @InjectMocks
    private AuthServiceImpl authService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private JwtProperties jwtProperties;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    // LOGIN
    @Test
    void login_success() {
        // given
        LoginRequest request = new LoginRequest();
        request.setUsername("user");
        request.setPassword("123");

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("user");
        user.setPassword("encoded");
        user.setEmail("test@gmail.com");
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.ACTIVATE);

        Mockito.when(userRepository.findByUsername("user"))
                .thenReturn(Optional.of(user));

        Mockito.when(passwordEncoder.matches("123", "encoded"))
                .thenReturn(true);

        Mockito.when(jwtService.generateToken(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn("access-token");

        Mockito.when(jwtService.generateRefreshToken(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn("refresh-token");

        JwtProperties.Access access = Mockito.mock(JwtProperties.Access.class);

        Mockito.when(jwtProperties.getAccess()).thenReturn(access);
        Mockito.when(access.getExpiresIn()).thenReturn(3600);

        // when
        AuthResponse response = authService.login(request);

        // then
        Assertions.assertNotNull(response);
        Assertions.assertEquals("access-token", response.getAccessToken());
        Assertions.assertEquals("refresh-token", response.getRefreshToken());
    }

    @Test
    void login_userNotFound_throwException() {
        // given
        LoginRequest request = new LoginRequest();
        request.setUsername("user");
        request.setPassword("123");

        Mockito.when(userRepository.findByUsername("user"))
                .thenReturn(Optional.empty());

        // when & then
        Assertions.assertThrows(BusinessException.class,
                () -> authService.login(request));
    }

    @Test
    void login_wrongPassword_throwException() {
        // given
        LoginRequest request = new LoginRequest();
        request.setUsername("user");
        request.setPassword("wrong");

        User user = new User();
        user.setUsername("user");
        user.setPassword("encoded");

        Mockito.when(userRepository.findByUsername("user"))
                .thenReturn(Optional.of(user));

        Mockito.when(passwordEncoder.matches("wrong", "encoded"))
                .thenReturn(false);

        // when & then
        Assertions.assertThrows(BusinessException.class,
                () -> authService.login(request));
    }

    @Test
    void login_firstLogin_true() {
        // given
        LoginRequest request = new LoginRequest();
        request.setUsername("user");
        request.setPassword("123");

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("user");
        user.setPassword("encoded");
        user.setEmail("test@gmail.com");
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.INACTIVATE); // 👈 branch

        Mockito.when(userRepository.findByUsername("user"))
                .thenReturn(Optional.of(user));

        Mockito.when(passwordEncoder.matches("123", "encoded"))
                .thenReturn(true);

        Mockito.when(jwtService.generateToken(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn("access-token");

        Mockito.when(jwtService.generateRefreshToken(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn("refresh-token");

        JwtProperties.Access access = Mockito.mock(JwtProperties.Access.class);

        Mockito.when(jwtProperties.getAccess()).thenReturn(access);
        Mockito.when(access.getExpiresIn()).thenReturn(3600);

        // when
        AuthResponse response = authService.login(request);

        // then
        Assertions.assertTrue(response.getMustChangePassword());
    }

    // REGISTER
    @Test
    void register_success() {
        // given
        RegisterRequest request = new RegisterRequest();
        request.setUsername("user");
        request.setPassword("123");
        request.setEmail("test@gmail.com");

        Mockito.when(userRepository.existsByUsername("user"))
                .thenReturn(false);

        Mockito.when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(false);

        Mockito.when(passwordEncoder.encode("123"))
                .thenReturn("encoded");

        User savedUser = new User();
        savedUser.setId(UUID.randomUUID());
        savedUser.setUsername("user");
        savedUser.setEmail("test@gmail.com");

        Mockito.when(userRepository.save(Mockito.any()))
                .thenReturn(savedUser);

        // when
        AuthUserDTO response = authService.register(request);

        // then
        Assertions.assertNotNull(response);
        Assertions.assertEquals("user", response.getUsername());

        Mockito.verify(passwordEncoder).encode("123");
        Mockito.verify(userRepository).save(Mockito.any());
    }

    @Test
    void register_usernameExists_throwException() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("user");
        request.setEmail("test@gmail.com");

        Mockito.when(userRepository.existsByUsername("user"))
                .thenReturn(true);

        Assertions.assertThrows(BusinessException.class,
                () -> authService.register(request));
    }

    @Test
    void register_emailExists_throwException() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("user");
        request.setEmail("test@gmail.com");

        Mockito.when(userRepository.existsByUsername("user"))
                .thenReturn(false);

        Mockito.when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(true);

        Assertions.assertThrows(BusinessException.class,
                () -> authService.register(request));
    }

    // CHANGE PASSWORD
    @Test
    void changePassword_success_andActivateUser() {
        String username = "user";

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("old");
        request.setNewPassword("new");

        User user = new User();
        user.setUsername(username);
        user.setPassword("encoded-old");
        user.setStatus(UserStatus.INACTIVATE); // 👈 branch

        Mockito.when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        Mockito.when(passwordEncoder.matches("old", "encoded-old"))
                .thenReturn(true);

        Mockito.when(passwordEncoder.matches("new", "encoded-old"))
                .thenReturn(false);

        Mockito.when(passwordEncoder.encode("new"))
                .thenReturn("encoded-new");

        // when
        authService.changePassword(username, request);

        // then
        Assertions.assertEquals("encoded-new", user.getPassword());
        Assertions.assertEquals(UserStatus.ACTIVATE, user.getStatus());

        Mockito.verify(userRepository).save(user);
    }

    @Test
    void changePassword_userNotFound_throwException() {
        Mockito.when(userRepository.findByUsername("user"))
                .thenReturn(Optional.empty());

        ChangePasswordRequest request = new ChangePasswordRequest();

        Assertions.assertThrows(BusinessException.class,
                () -> authService.changePassword("user", request));
    }

    @Test
    void changePassword_wrongOldPassword_throwException() {
        String username = "user";

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("wrong");
        request.setNewPassword("new");

        User user = new User();
        user.setUsername(username);
        user.setPassword("encoded-old");

        Mockito.when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        Mockito.when(passwordEncoder.matches("wrong", "encoded-old"))
                .thenReturn(false);

        Assertions.assertThrows(BusinessException.class,
                () -> authService.changePassword(username, request));
    }

    @Test
    void changePassword_duplicatePassword_throwException() {
        String username = "user";

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("old");
        request.setNewPassword("old"); // 👈 trùng

        User user = new User();
        user.setUsername(username);
        user.setPassword("encoded-old");

        Mockito.when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        Mockito.when(passwordEncoder.matches("old", "encoded-old"))
                .thenReturn(true); // pass check 1

        Mockito.when(passwordEncoder.matches("old", "encoded-old"))
                .thenReturn(true); // 👈 check duplicate

        Assertions.assertThrows(BusinessException.class,
                () -> authService.changePassword(username, request));
    }

    @Test
    void changePassword_success_userAlreadyActive() {
        String username = "user";

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("old");
        request.setNewPassword("new");

        User user = new User();
        user.setUsername(username);
        user.setPassword("encoded-old");
        user.setStatus(UserStatus.ACTIVATE); // 👈 không đổi status

        Mockito.when(userRepository.findByUsername(username))
                .thenReturn(Optional.of(user));

        Mockito.when(passwordEncoder.matches("old", "encoded-old"))
                .thenReturn(true);

        Mockito.when(passwordEncoder.matches("new", "encoded-old"))
                .thenReturn(false);

        Mockito.when(passwordEncoder.encode("new"))
                .thenReturn("encoded-new");

        authService.changePassword(username, request);

        Assertions.assertEquals(UserStatus.ACTIVATE, user.getStatus());
        Mockito.verify(userRepository).save(user);
    }

    @Test
    void refresh_success() {
        // given
        UUID userId = UUID.randomUUID();

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("old-refresh");

        User user = new User();
        user.setId(userId);
        user.setUsername("user");
        user.setEmail("test@gmail.com");
        user.setRole(UserRole.USER);

        JwtProperties.Access access = Mockito.mock(JwtProperties.Access.class);

        Mockito.when(jwtService.extractId("old-refresh"))
                .thenReturn(userId);

        Mockito.when(refreshTokenService.get(userId.toString()))
                .thenReturn("old-refresh");

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        Mockito.when(jwtService.generateRefreshToken(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn("new-refresh");

        Mockito.when(jwtService.generateToken(Mockito.any(), Mockito.any(), Mockito.any()))
                .thenReturn("new-access");

        Mockito.when(jwtProperties.getAccess()).thenReturn(access);
        Mockito.when(access.getExpiresIn()).thenReturn(3600);

        // when
        AuthResponse response = authService.refresh(request);

        // then
        Assertions.assertNotNull(response);
        Assertions.assertEquals("new-access", response.getAccessToken());
        Assertions.assertEquals("new-refresh", response.getRefreshToken());

        // verify rotate token
        Mockito.verify(refreshTokenService)
                .save(userId.toString(), "new-refresh");
    }

    @Test
    void refresh_tokenNotFound() {
        UUID userId = UUID.randomUUID();

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("token");

        Mockito.when(jwtService.extractId("token"))
                .thenReturn(userId);

        Mockito.when(refreshTokenService.get(userId.toString()))
                .thenReturn(null);

        Assertions.assertThrows(BusinessException.class,
                () -> authService.refresh(request));
    }

    @Test
    void refresh_tokenMismatch() {
        UUID userId = UUID.randomUUID();

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("token");

        Mockito.when(jwtService.extractId("token"))
                .thenReturn(userId);

        Mockito.when(refreshTokenService.get(userId.toString()))
                .thenReturn("different-token");

        Assertions.assertThrows(BusinessException.class,
                () -> authService.refresh(request));
    }

    @Test
    void refresh_userNotFound() {
        UUID userId = UUID.randomUUID();

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("token");

        Mockito.when(jwtService.extractId("token"))
                .thenReturn(userId);

        Mockito.when(refreshTokenService.get(userId.toString()))
                .thenReturn("token");

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        Assertions.assertThrows(BusinessException.class,
                () -> authService.refresh(request));
    }

    @Test
    void logout_success_withRefreshToken() {
        // given
        UUID userId = UUID.randomUUID();
        String token = "access-token";
        String header = "Bearer " + token;

        Mockito.when(jwtService.extractId(token))
                .thenReturn(userId);

        Mockito.when(refreshTokenService.get(userId.toString()))
                .thenReturn("refresh-token");

        // when
        authService.logout(header);

        // then
        Mockito.verify(tokenBlacklistService)
                .blacklist(token);

        Mockito.verify(refreshTokenService)
                .get(userId.toString());

        Mockito.verify(refreshTokenService)
                .delete(userId.toString());
    }

    @Test
    void logout_success_noRefreshToken() {
        // given
        UUID userId = UUID.randomUUID();
        String token = "access-token";
        String header = "Bearer " + token;

        Mockito.when(jwtService.extractId(token))
                .thenReturn(userId);

        Mockito.when(refreshTokenService.get(userId.toString()))
                .thenReturn(null);

        // when
        authService.logout(header);

        // then
        Mockito.verify(tokenBlacklistService)
                .blacklist(token);

        Mockito.verify(refreshTokenService)
                .delete(userId.toString());
    }

    @Test
    void logout_headerNull() {
        Assertions.assertThrows(BusinessException.class,
                () -> authService.logout(null));
    }

    @Test
    void logout_invalidHeaderFormat() {
        String header = "Invalid token";

        Assertions.assertThrows(BusinessException.class,
                () -> authService.logout(header));
    }

    @Test
    void logout_missingBearerPrefix() {
        String header = "access-token";

        Assertions.assertThrows(BusinessException.class,
                () -> authService.logout(header));
    }
}