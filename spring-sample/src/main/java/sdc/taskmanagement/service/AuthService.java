package sdc.taskmanagement.service;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.auth.*;

public interface AuthService {

    /**
     * Authenticates user and generates JWT tokens.
     *
     * <p>Flow:
     * <ul>
     *     <li>Find user by username</li>
     *     <li>Validate password using PasswordEncoder</li>
     *     <li>Generate access token and refresh token</li>
     *     <li>Return authentication response with user info</li>
     * </ul>
     *
     * @param request login request containing username and password
     * @return AuthResponse containing access token, refresh token, expiration time, and user info
     *
     * @throws BusinessException if username does not exist or password is incorrect
     */
    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest requestRefreshToken);

    /**
     * Registers a new user account.
     *
     * <p>Flow:
     * <ul>
     *     <li>Trim and normalize username and email</li>
     *     <li>Check if username already exists</li>
     *     <li>Check if email already exists</li>
     *     <li>Encode password</li>
     *     <li>Create new user with default role USER and status INACTIVATE</li>
     *     <li>Save user to database</li>
     * </ul>
     *
     * @param request registration request containing username, email, and password
     * @return AuthUserDTO containing basic user information
     *
     * @throws BusinessException if username or email already exists
     */
    AuthUserDTO register(RegisterRequest request);

    /**
     * Changes password for an existing user.
     *
     * <p>Flow:
     * <ul>
     *     <li>Find user by username</li>
     *     <li>Validate old password</li>
     *     <li>Ensure new password is different from old password</li>
     *     <li>Encode and update new password</li>
     *     <li>Save updated user</li>
     * </ul>
     *
     * @param username the username of the current authenticated user
     * @param request contains old password and new password
     *
     * @throws BusinessException if:
     * <ul>
     *     <li>User not found</li>
     *     <li>Old password is incorrect</li>
     *     <li>New password is the same as old password</li>
     * </ul>
     */
    void changePassword(String username, ChangePasswordRequest request);

    void logout(String authorizationHeader);
}
