package sdc.taskmanagement.service.impl;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.user.*;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.CommonErrorCode;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.enums.UserStatus;
import sdc.taskmanagement.model.UserSpecification;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.UserService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final SecurityUtil securityUtil;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserSearchResponse search(UserSearchRequest request) {

        String sortBy = "createdAt";
        String sortOrder = "asc";

        if (request.getSort() != null) {
            if (request.getSort().getSortBy() != null) {
                sortBy = request.getSort().getSortBy();
            }
            if (request.getSort().getSortOrder() != null) {
                sortOrder = request.getSort().getSortOrder();
            }
        }

        Sort sort = Sort.by(
                sortOrder.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC,
                sortBy
        );

        Pageable pageable = PageRequest.of(
                request.getPagination().getPage() - 1,
                request.getPagination().getPageSize(),
                sort
        );

        Specification<User> spec = UserSpecification.build(request);

        Page<User> page = userRepository.findAll(spec, pageable);

        // map items
        List<UserSearchResponse.UserItem> items = page.getContent()
                .stream()
                .map(u -> UserSearchResponse.UserItem.builder()
                        .id(u.getId())
                        .username(u.getUsername())
                        .email(u.getEmail())
                        .build())
                .toList();

        return UserSearchResponse.builder()
                .items(items)
                .pagination(UserSearchResponse.Pagination.builder()
                        .page(page.getNumber() + 1)
                        .pageSize(page.getSize())
                        .total(page.getTotalElements())
                        .totalPages(page.getTotalPages())
                        .hasNext(page.hasNext())
                        .build())
                .build();
    }

    /**
     * <PRE>
     * 1.Function name: getUserById
     * 2.The outline: Find a user by id and map user detail without password.
     * </PRE>
     *
     * @param userId ID of the user to retrieve
     * @return user detail without password
     * @throws BusinessException if user is not found
     */
    @Override
    public UserDetailResponse getUserById(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));

        return UserDetailResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .status(user.getStatus())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .deletedAt(user.getDeletedAt())
                .build();
    }

    @Override
    @Transactional
    public UpdateUserResponse updateUser(UUID userId, UpdateUserRequest request) {

        securityUtil.checkPermission(userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(UserErrorCode.NOT_FOUND));

        String newUsername = request.getUsername() != null
                ? request.getUsername().trim()
                : null;

        String newEmail = request.getEmail() != null
                ? request.getEmail().trim().toLowerCase()
                : null;

        updateUsernameIfChanged(user, newUsername);
        updateEmailIfChanged(user, newEmail);

        if (request.getFullname() != null) {
            user.setFullName(request.getFullname().trim());
        }

        if (request.getPhone() != null) {
            user.setPhone(request.getPhone().trim());
        }

        userRepository.save(user);

        return UpdateUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .build();
    }

    /**
     * <PRE>
     * 1.Function name: updateUsernameIfChanged
     * 2.The outline:
     *         Update the user's username if a new value is provided and
     *         differs from the current one, checking uniqueness first.
     *
     * 3.Function explanation:
     *         Skips if newUsername is null or unchanged. Otherwise checks
     *         the repository for duplicates and throws USERNAME_EXISTS if
     *         found, then sets the new username.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param user       the user entity to update
     * @param newUsername the new username value, may be null
     */
    private void updateUsernameIfChanged(User user, String newUsername) {
        if (newUsername != null && !newUsername.equals(user.getUsername())) {
            if (userRepository.existsByUsername(newUsername)) {
                throw new BusinessException(UserErrorCode.USERNAME_EXISTS);
            }
            log.debug("Updating username to {}", newUsername);
            user.setUsername(newUsername);
        }
    }

    /**
     * <PRE>
     * 1.Function name: updateEmailIfChanged
     * 2.The outline:
     *         Update the user's email if a new value is provided and
     *         differs from the current one, checking uniqueness first.
     *
     * 3.Function explanation:
     *         Skips if newEmail is null or unchanged. Otherwise checks
     *         the repository for duplicates and throws EMAIL_EXISTS if
     *         found, then sets the new email.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param user     the user entity to update
     * @param newEmail the new email value, may be null
     */
    private void updateEmailIfChanged(User user, String newEmail) {
        if (newEmail != null && !newEmail.equals(user.getEmail())) {
            if (userRepository.existsByEmail(newEmail)) {
                throw new BusinessException(UserErrorCode.EMAIL_EXISTS);
            }
            log.debug("Updating email to {}", newEmail);
            user.setEmail(newEmail);
        }
    }

    @Override
    public ImportUserResponse importUsers(MultipartFile file) {

        List<ImportUserResponse.ErrorItem> errors = new ArrayList<>();

        int total = 0;
        int success = 0;
        int failed = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream()))) {

            String line;
            int row = 0;

            while ((line = reader.readLine()) != null) {
                row++;

                // skip header
                if (row == 1) continue;

                total++;

                String error = processRow(line);
                if (error != null) {
                    failed++;
                    errors.add(
                            ImportUserResponse.ErrorItem.builder()
                                    .row(row)
                                    .error(error)
                                    .build()
                    );
                } else {
                    success++;
                }
            }

        } catch (Exception e) {
            throw new BusinessException(CommonErrorCode.INVALID_CSV_FORMAT);
        }

        return ImportUserResponse.builder()
                .total(total)
                .success(success)
                .failed(failed)
                .errors(errors)
                .build();
    }

    /**
     * <PRE>
     * 1.Function name: processRow
     * 2.The outline:
     *         Parse a single CSV row, validate the fields, check for duplicate
     *         username, create and persist the user entity.
     *
     * 3.Function explanation:
     *         Splits the line by comma, extracts email/username/password,
     *         validates required fields via getRequired, checks username
     *         uniqueness, encodes the password, builds a User entity, and
     *         saves it. Returns null on success or the error message on failure.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param line a single CSV data row (without header)
     * @return null if processed successfully, or the error message if an exception occurred
     */
    private String processRow(String line) {
        try {
            String[] cols = line.split(",");

            String email = getRequired(cols, 0);
            String username = getRequired(cols, 1);
            String password = getRequired(cols, 2);

            if (userRepository.existsByUsername(username)) {
                throw new BusinessException(UserErrorCode.USERNAME_EXISTS);
            }

            User user = User.builder()
                    .username(username)
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .role(UserRole.USER)
                    .status(UserStatus.INACTIVATE)
                    .createdAt(OffsetDateTime.now())
                    .updatedAt(OffsetDateTime.now())
                    .fullName(username)
                    .build();

            userRepository.save(user);
            return null;

        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private String getRequired(String[] cols, int index) {
        if (cols.length <= index || cols[index].isBlank()) {
            throw new BusinessException(CommonErrorCode.INVALID_DATA);
        }
        return cols[index].trim();
    }


}
