package sdc.taskmanagement.common.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.AuthErrorCode;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.repository.UserRepository;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityUtilTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private SecurityUtil securityUtil;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String USERNAME = "testuser";
    private User testUser;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        testUser = new User();
        testUser.setId(USER_ID);
        testUser.setUsername(USERNAME);
        testUser.setEmail("test@example.com");
        testUser.setRole(UserRole.ADMIN);
        testUser.setPassword("encoded-pass");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // ---- getCurrentUser ----

    @Test
    void getCurrentUser_shouldReturnUser() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.getName()).thenReturn(USERNAME);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(testUser));

        User result = securityUtil.getCurrentUser();

        assertThat(result).isSameAs(testUser);
        assertThat(result.getUsername()).isEqualTo(USERNAME);
    }

    @Test
    void getCurrentUser_whenUserNotFound_shouldThrow() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.getName()).thenReturn("unknown");
        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> securityUtil.getCurrentUser())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(UserErrorCode.NOT_FOUND));
    }

    // ---- getCurrentUserIdFromToken ----

    @Test
    void getCurrentUserIdFromToken_withUuidDetails_shouldReturnId() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getDetails()).thenReturn(USER_ID);

        UUID result = securityUtil.getCurrentUserIdFromToken();

        assertThat(result).isEqualTo(USER_ID);
    }

    @Test
    void getCurrentUserIdFromToken_withStringDetails_shouldConvert() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getDetails()).thenReturn(USER_ID.toString());

        UUID result = securityUtil.getCurrentUserIdFromToken();

        assertThat(result).isEqualTo(USER_ID);
    }

    @Test
    void getCurrentUserIdFromToken_withNullDetails_shouldThrow() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getDetails()).thenReturn(null);

        assertThatThrownBy(() -> securityUtil.getCurrentUserIdFromToken())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_INVALID_TOKEN));
    }

    @Test
    void getCurrentUserIdFromToken_withInvalidStringDetails_shouldThrow() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getDetails()).thenReturn("not-a-uuid");

        assertThatThrownBy(() -> securityUtil.getCurrentUserIdFromToken())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_INVALID_TOKEN));
    }

    @Test
    void getCurrentUserIdFromToken_withNonUuidObject_shouldTryToString() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        UUID id = USER_ID;
        when(authentication.getDetails()).thenReturn(id);

        UUID result = securityUtil.getCurrentUserIdFromToken();

        assertThat(result).isEqualTo(USER_ID);
    }

    // ---- getCurrentUserRoleFromToken ----

    @Test
    void getCurrentUserRoleFromToken_withRolePrefix_shouldStripRolePrefix() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getAuthorities())
                .thenReturn((List) List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        UserRole result = securityUtil.getCurrentUserRoleFromToken();

        assertThat(result).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void getCurrentUserRoleFromToken_withoutRolePrefix_shouldUseAsIs() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getAuthorities())
                .thenReturn((List) List.of(new SimpleGrantedAuthority("USER")));

        UserRole result = securityUtil.getCurrentUserRoleFromToken();

        assertThat(result).isEqualTo(UserRole.USER);
    }

    @Test
    void getCurrentUserRoleFromToken_withNullAuthorities_shouldThrow() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getAuthorities()).thenReturn(null);

        assertThatThrownBy(() -> securityUtil.getCurrentUserRoleFromToken())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_INVALID_TOKEN));
    }

    @Test
    void getCurrentUserRoleFromToken_withEmptyAuthorities_shouldThrow() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getAuthorities()).thenReturn(Collections.emptyList());

        assertThatThrownBy(() -> securityUtil.getCurrentUserRoleFromToken())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_INVALID_TOKEN));
    }

    @Test
    void getCurrentUserRoleFromToken_withInvalidRoleString_shouldThrow() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getAuthorities())
                .thenReturn((List) List.of(new SimpleGrantedAuthority("ROLE_INVALID_ROLE")));

        assertThatThrownBy(() -> securityUtil.getCurrentUserRoleFromToken())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_INVALID_TOKEN));
    }

    // ---- common auth checks ----

    @Test
    void getCurrentUserIdFromToken_whenNotAuthenticated_shouldThrow() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> securityUtil.getCurrentUserIdFromToken())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_UNAUTHORIZED));
    }

    @Test
    void getCurrentUserRoleFromToken_whenNotAuthenticated_shouldThrow() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> securityUtil.getCurrentUserRoleFromToken())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_UNAUTHORIZED));
    }

    @Test
    void getCurrentUserIdFromToken_whenAuthenticationNull_shouldThrow() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> securityUtil.getCurrentUserIdFromToken())
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_UNAUTHORIZED));
    }

    // ---- isAdmin ----

    @Test
    void isAdmin_withAdminRole_shouldReturnTrue() {
        testUser.setRole(UserRole.ADMIN);

        boolean result = securityUtil.isAdmin(testUser);

        assertThat(result).isTrue();
    }

    @Test
    void isAdmin_withUserRole_shouldReturnFalse() {
        testUser.setRole(UserRole.USER);

        boolean result = securityUtil.isAdmin(testUser);

        assertThat(result).isFalse();
    }

    // ---- checkPermission ----

    @Test
    void checkPermission_asAdmin_shouldPass() {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.getName()).thenReturn(USERNAME);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(testUser));

        securityUtil.checkPermission(UUID.randomUUID());

        verify(userRepository).findByUsername(USERNAME);
    }

    @Test
    void checkPermission_asSameUser_shouldPass() {
        testUser.setRole(UserRole.USER);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.getName()).thenReturn(USERNAME);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(testUser));

        securityUtil.checkPermission(USER_ID);

        verify(userRepository).findByUsername(USERNAME);
    }

    @Test
    void checkPermission_asDifferentUser_shouldThrow() {
        testUser.setRole(UserRole.USER);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(authentication.getName()).thenReturn(USERNAME);
        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(testUser));

        UUID targetUserId = UUID.randomUUID();

        assertThatThrownBy(() -> securityUtil.checkPermission(targetUserId))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(AuthErrorCode.AUTH_FORBIDDEN));
    }
}
