package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.JwtProperties;
import sdc.taskmanagement.common.security.JwtService;
import sdc.taskmanagement.dto.auth.*;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.AuthErrorCode;
import sdc.taskmanagement.enums.CommonErrorCode;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.enums.UserStatus;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.AuthService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProperties jwtProperties;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    public AuthResponse login(LoginRequest request) {

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(AuthErrorCode.AUTH_USER_NOT_FOUND));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(AuthErrorCode.AUTH_LOGIN_FAILED);
        }
        Boolean isFirstLogin = false;
        if (user.getStatus().equals(UserStatus.INACTIVATE)){
            isFirstLogin = true;
        }

        AuthUserDTO authUser = new AuthUserDTO(user.getId(), user.getUsername(), user.getEmail());

        String accessToken = jwtService.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        String refreshToken = jwtService.generateRefreshToken(user.getUsername(), user.getRole().name(), user.getId());

        refreshTokenService.save(user.getId().toString(), refreshToken);

        return new AuthResponse(accessToken, refreshToken, jwtProperties.getAccess().getExpiresIn(), authUser, isFirstLogin);
    }

    @Override
    public AuthResponse refresh(RefreshTokenRequest requestRefreshToken) {

        UUID userId = jwtService.extractId(requestRefreshToken.getRefreshToken());

        String storedToken = refreshTokenService.get(userId.toString());

        if (!Objects.equals(storedToken, requestRefreshToken.getRefreshToken())) {
            throw new BusinessException(AuthErrorCode.AUTH_INVALID_CREDENTIALS);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));

        String newRefreshToken = jwtService.generateRefreshToken(user.getUsername(), user.getRole().name(), user.getId());
        refreshTokenService.save(userId.toString(), newRefreshToken);

        String newAccessToken = jwtService.generateToken(user.getUsername(), user.getRole().name(), user.getId());

        AuthUserDTO authUser = new AuthUserDTO(user.getId(), user.getUsername(), user.getEmail());

        return new AuthResponse(newAccessToken, newRefreshToken, jwtProperties.getAccess().getExpiresIn(), authUser, false);
    }

    @Override
    public AuthUserDTO register(RegisterRequest request){

        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new BusinessException(UserErrorCode.USERNAME_EXISTS);
        }

        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(UserErrorCode.EMAIL_EXISTS);
        }

        User user = User.builder()
                .username(username)
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(UserRole.USER)
                .status(UserStatus.INACTIVATE)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .fullName(username)
                .build();

        userRepository.save(user);

        return new AuthUserDTO(user.getId(), user.getUsername(), user.getEmail());
    }

    @Override
    public void changePassword(String username, ChangePasswordRequest request){

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(UserErrorCode.INVALID_PASSWORD);
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BusinessException(UserErrorCode.PASSWORD_DUPLICATE);
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));

        if (user.getStatus().equals(UserStatus.INACTIVATE)){
            user.setStatus(UserStatus.ACTIVATE);
        }

        userRepository.save(user);
    }

    @Override
    public void logout(String authorizationHeader) {

        String token = extractToken(authorizationHeader);
        UUID userId = jwtService.extractId(token);

        tokenBlacklistService.blacklist(token);

        String cachedToken = refreshTokenService.get(userId.toString());

        if (cachedToken == null) {
            log.warn("Logout: no refresh token found for user {}", userId);
        } else {
            log.debug("Logout: found refresh token for user {}", userId);
        }

        refreshTokenService.delete(userId.toString());

        log.debug("Logout success for user {}", userId);
    }
    private String extractToken(String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
        }
        return header.substring(7);
    }
}
