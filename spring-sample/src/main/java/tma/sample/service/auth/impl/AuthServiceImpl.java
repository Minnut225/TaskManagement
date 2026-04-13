package tma.sample.service.auth.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tma.sample.common.security.JwtProperties;
import tma.sample.common.security.JwtService;
import tma.sample.common.enums.UserRole;
import tma.sample.common.enums.UserStatus;
import tma.sample.common.exception.BusinessException;
import tma.sample.common.exception.auth.AuthErrorCode;
import tma.sample.common.exception.user.UserErrorCode;
import tma.sample.dto.auth.*;
import tma.sample.entity.User;
import tma.sample.repository.UserRepository;
import tma.sample.service.auth.AuthService;

import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProperties jwtProperties;

    @Override
    public AuthResponse login(LoginRequest request) {

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(AuthErrorCode.AUTH_LOGIN_FAILED));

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

        return new AuthResponse(accessToken, refreshToken, jwtProperties.getAccess().getExpiresIn(), authUser, isFirstLogin);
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

        userRepository.save(user);
    }
}
