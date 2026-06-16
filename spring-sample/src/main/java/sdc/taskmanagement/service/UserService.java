package sdc.taskmanagement.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.user.*;

import java.util.UUID;

@Service
public interface UserService {

    /**
     * Search users with dynamic conditions, pagination, and sorting.
     *
     * <p>This method supports:
     * <ul>
     *     <li>Keyword search (username OR email, case-insensitive)</li>
     *     <li>Filtering by email, username, role, and active status</li>
     *     <li>Pagination (page, pageSize)</li>
     *     <li>Sorting (sortBy, sortOrder)</li>
     * </ul>
     *
     * @param request the search request containing keyword, filters, pagination, and sort options
     * @return UserSearchResponse containing list of users and pagination metadata
     *
     * @throws IllegalArgumentException if pagination or sort parameters are invalid
     */
    UserSearchResponse search(UserSearchRequest request);

    /**
     * <PRE>
     * 1.Function name: getUserById
     * 2.The outline: Get user detail by user id.
     * </PRE>
     *
     * @param userId ID of the user to retrieve
     * @return user detail without password
     * @throws BusinessException if user is not found
     */
    UserDetailResponse getUserById(UUID userId);

    /**
     * Updates user information by ID.
     *
     * <p>Flow:
     * <ul>
     *     <li>Find user by ID</li>
     *     <li>Validate username/email uniqueness if changed</li>
     *     <li>Update allowed fields</li>
     *     <li>Save updated user</li>
     * </ul>
     *
     * @param id ID of the user to update
     * @param request update request containing new user information
     * @return updated user info as DTO
     *
     * @throws BusinessException if user not found or username/email already exists
     */
    UpdateUserResponse updateUser(UUID id, UpdateUserRequest request);

    /**
     * Imports a list of users into the system.
     *
     * <p>This method processes the input data, validates user information
     * (e.g., username uniqueness, required fields), and saves valid users.
     * Duplicate or invalid entries are skipped or reported.</p>
     *
     * @param file the request file containing user data to import
     * @return total number of users successfully imported
     * @throws BusinessException if import validation fails
     */
    ImportUserResponse importUsers(MultipartFile file);
}
