package tma.sample.common.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import tma.sample.common.enums.UserRole;
import tma.sample.common.exception.BusinessException;
import tma.sample.common.exception.auth.AuthErrorCode;
import tma.sample.common.exception.user.UserErrorCode;
import tma.sample.entity.User;
import tma.sample.repository.UserRepository;

import java.util.Collection;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SecurityUtil {

    private final UserRepository userRepository;

    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();

        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));
    }

    public UUID getCurrentUserIdFromToken() {
        Authentication authentication = getCurrentAuthentication();
        Object details = authentication.getDetails();

        if (details == null) {
            throw new BusinessException(AuthErrorCode.AUTH_INVALID_TOKEN);
        }

        if (details instanceof UUID id) {
            return id;
        }

        try {
            return UUID.fromString(details.toString());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(AuthErrorCode.AUTH_INVALID_TOKEN);
        }
    }

    public UserRole getCurrentUserRoleFromToken() {
        Authentication authentication = getCurrentAuthentication();
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();

        if (authorities == null || authorities.isEmpty()) {
            throw new BusinessException(AuthErrorCode.AUTH_INVALID_TOKEN);
        }

        String role = authorities.iterator().next().getAuthority();
        try {
            return UserRole.valueOf(role);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(AuthErrorCode.AUTH_INVALID_TOKEN);
        }
    }

    private Authentication getCurrentAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException(AuthErrorCode.AUTH_UNAUTHORIZED);
        }
        return authentication;
    }

    public boolean isAdmin(User user) {
        return user.getRole() == UserRole.ADMIN;
    }

    public void checkPermission(UUID targetUserId) {
        User currentUser = getCurrentUser();

        if (!isAdmin(currentUser) && !currentUser.getId().equals(targetUserId)) {
            throw new BusinessException(AuthErrorCode.AUTH_FORBIDDEN);
        }
    }
}
