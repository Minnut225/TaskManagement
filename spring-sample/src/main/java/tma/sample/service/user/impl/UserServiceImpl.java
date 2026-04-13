package tma.sample.service.user.impl;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tma.sample.common.enums.UserRole;
import tma.sample.common.enums.UserStatus;
import tma.sample.common.exception.BusinessException;
import tma.sample.common.exception.CommonErrorCode;
import tma.sample.common.exception.user.UserErrorCode;
import tma.sample.common.security.SecurityUtil;
import tma.sample.dto.user.*;
import tma.sample.entity.User;
import tma.sample.repository.UserRepository;
import tma.sample.service.user.UserService;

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

        Sort sort = Sort.by(
                request.getSort().getSortOrder().equalsIgnoreCase("desc")
                        ? Sort.Direction.DESC
                        : Sort.Direction.ASC,
                request.getSort().getSortBy()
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
                        .page(page.getNumber())
                        .pageSize(page.getSize())
                        .total(page.getTotalElements())
                        .totalPages(page.getTotalPages())
                        .hasNext(page.hasNext())
                        .build())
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

        if (newUsername != null && !newUsername.equals(user.getUsername())) {
            if (userRepository.existsByUsername(newUsername)) {
                throw new BusinessException(UserErrorCode.USERNAME_EXISTS);
            }
            user.setUsername(newUsername);
        }

        if (newEmail != null && !newEmail.equals(user.getEmail())) {
            if (userRepository.existsByEmail(newEmail)) {
                throw new BusinessException(UserErrorCode.EMAIL_EXISTS);
            }
            user.setEmail(newEmail);
        }

        if (request.getFullName() != null) {
            user.setFullName(request.getFullName().trim());
        }

        userRepository.save(user);

        return UpdateUserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .build();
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

                try {
                    String[] cols = line.split(",");

                    String email = getRequired(cols, 0, "Email is required");
                    String username = getRequired(cols, 1, "Username is required");
                    String password = getRequired(cols, 2, "Password is required");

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
                    success++;


                } catch (Exception e) {
                    failed++;
                    errors.add(
                            ImportUserResponse.ErrorItem.builder()
                                    .row(row)
                                    .error(e.getMessage())
                                    .build()
                    );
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

    private String getRequired(String[] cols, int index, String message) {
        if (cols.length <= index || cols[index].isBlank()) {
            throw new BusinessException(CommonErrorCode.INVALID_DATA);
        }
        return cols[index].trim();
    }


}
