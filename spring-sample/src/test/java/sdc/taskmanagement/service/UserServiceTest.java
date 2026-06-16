package sdc.taskmanagement.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.user.*;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.repository.UserRepository;
import sdc.taskmanagement.service.impl.UserServiceImpl;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @InjectMocks
    private UserServiceImpl userService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private SecurityUtil securityUtil;

    @Test
    void search_success_defaultSort() {
        // given
        UserSearchRequest request = new UserSearchRequest();

        UserSearchRequest.Pagination pagination = new UserSearchRequest.Pagination();
        pagination.setPage(1);
        pagination.setPageSize(10);
        request.setPagination(pagination);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("user1");
        user.setEmail("user1@gmail.com");

        Page<User> mockPage = new PageImpl<>(
                List.of(user),
                PageRequest.of(0, 10),
                1
        );

        Mockito.when(userRepository.findAll(
                Mockito.any(Specification.class),
                Mockito.any(Pageable.class)
        )).thenReturn(mockPage);

        // when
        UserSearchResponse response = userService.search(request);

        // then
        Assertions.assertNotNull(response);
        Assertions.assertEquals(1, response.getItems().size());
        Assertions.assertEquals("user1", response.getItems().get(0).getUsername());

        Assertions.assertEquals(1, response.getPagination().getPage());
        Assertions.assertEquals(10, response.getPagination().getPageSize());
        Assertions.assertEquals(1, response.getPagination().getTotal());
    }

    @Test
    void search_withSortDesc() {
        // given
        UserSearchRequest request = new UserSearchRequest();

        UserSearchRequest.Pagination pagination = new UserSearchRequest.Pagination();
        pagination.setPage(1);
        pagination.setPageSize(5);
        request.setPagination(pagination);

        UserSearchRequest.Sort sort = new UserSearchRequest.Sort();
        sort.setSortBy("username");
        sort.setSortOrder("desc");
        request.setSort(sort);

        Page<User> mockPage = new PageImpl<>(List.of(), PageRequest.of(0, 5), 0);

        Mockito.when(userRepository.findAll(
                Mockito.any(Specification.class),
                Mockito.any(Pageable.class)
        )).thenReturn(mockPage);

        // when
        userService.search(request); // ✅ MUST call

        // then
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        Mockito.verify(userRepository)
                .findAll(Mockito.any(Specification.class), captor.capture());

        Pageable pageable = captor.getValue();

        Assertions.assertEquals(0, pageable.getPageNumber());
        Assertions.assertEquals(5, pageable.getPageSize());

        Sort.Order order = pageable.getSort().getOrderFor("username");
        Assertions.assertEquals(Sort.Direction.DESC, order.getDirection());
    }

    @Test
    void search_withSortAsc() {
        UserSearchRequest request = new UserSearchRequest();

        UserSearchRequest.Pagination pagination = new UserSearchRequest.Pagination();
        pagination.setPage(2);
        pagination.setPageSize(10);
        request.setPagination(pagination);

        UserSearchRequest.Sort sort = new UserSearchRequest.Sort();
        sort.setSortBy("email");
        sort.setSortOrder("asc");
        request.setSort(sort);

        Page<User> mockPage = new PageImpl<>(List.of(), PageRequest.of(1, 10), 0);

        Mockito.when(userRepository.findAll(
                Mockito.any(Specification.class),
                Mockito.any(Pageable.class)
        )).thenReturn(mockPage);

        userService.search(request);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        Mockito.verify(userRepository).findAll(Mockito.any(Specification.class), pageableCaptor.capture());

        Pageable pageable = pageableCaptor.getValue();

        Assertions.assertEquals(1, pageable.getPageNumber());
        Assertions.assertEquals(Sort.Direction.ASC,
                pageable.getSort().getOrderFor("email").getDirection());
    }

    @Test
    void search_emptyResult() {
        UserSearchRequest request = new UserSearchRequest();

        UserSearchRequest.Pagination pagination = new UserSearchRequest.Pagination();
        pagination.setPage(1);
        pagination.setPageSize(10);
        request.setPagination(pagination);

        Page<User> mockPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);

        Mockito.when(userRepository.findAll(
                Mockito.any(Specification.class),
                Mockito.any(Pageable.class)
        )).thenReturn(mockPage);

        UserSearchResponse response = userService.search(request);

        Assertions.assertTrue(response.getItems().isEmpty());
        Assertions.assertEquals(0, response.getPagination().getTotal());
        Assertions.assertFalse(response.getPagination().isHasNext());
    }

    @Test
    void search_multipleItems_hasNext() {
        UserSearchRequest request = new UserSearchRequest();

        UserSearchRequest.Pagination pagination = new UserSearchRequest.Pagination();
        pagination.setPage(1);
        pagination.setPageSize(1); // 👈 nhỏ để có next
        request.setPagination(pagination);

        User user1 = new User();
        user1.setId(UUID.randomUUID());
        user1.setUsername("u1");
        user1.setEmail("u1@gmail.com");

        Page<User> mockPage = new PageImpl<>(
                List.of(user1),
                PageRequest.of(0, 1),
                2 // total > pageSize => hasNext = true
        );

        Mockito.when(userRepository.findAll(
                Mockito.any(Specification.class),
                Mockito.any(Pageable.class)
        )).thenReturn(mockPage);

        UserSearchResponse response = userService.search(request);

        Assertions.assertEquals(1, response.getItems().size());
        Assertions.assertTrue(response.getPagination().isHasNext());
        Assertions.assertEquals(2, response.getPagination().getTotal());
    }

    @Test
    void getUserById_success_returnsDetailWithoutPassword() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setUsername("alice");
        user.setFullName("Alice");
        user.setEmail("alice@gmail.com");
        user.setPhone("0123456789");
        user.setStatus(sdc.taskmanagement.enums.UserStatus.ACTIVATE);
        user.setRole(sdc.taskmanagement.enums.UserRole.USER);
        user.setPassword("encoded-password");

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        UserDetailResponse response = userService.getUserById(userId);

        Assertions.assertEquals(userId, response.getId());
        Assertions.assertEquals("alice", response.getUsername());
        Assertions.assertEquals("Alice", response.getFullName());
        Assertions.assertEquals("alice@gmail.com", response.getEmail());
        Assertions.assertEquals("0123456789", response.getPhone());
        Assertions.assertEquals(sdc.taskmanagement.enums.UserStatus.ACTIVATE, response.getStatus());
        Assertions.assertEquals(sdc.taskmanagement.enums.UserRole.USER, response.getRole());
    }

    @Test
    void getUserById_notFound_throwException() {
        UUID userId = UUID.randomUUID();

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        Assertions.assertThrows(BusinessException.class,
                () -> userService.getUserById(userId));
    }

    @Test
    void updateUser_success_fullUpdate() {
        UUID userId = UUID.randomUUID();

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername(" newUser ");
        request.setEmail(" NEW@GMAIL.COM ");
        request.setFullname(" John Doe ");

        User user = new User();
        user.setId(userId);
        user.setUsername("oldUser");
        user.setEmail("old@gmail.com");
        user.setFullName("Old Name");

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        Mockito.when(userRepository.existsByUsername("newUser"))
                .thenReturn(false);

        Mockito.when(userRepository.existsByEmail("new@gmail.com"))
                .thenReturn(false);

        userService.updateUser(userId, request);

        Assertions.assertEquals("newUser", user.getUsername());
        Assertions.assertEquals("new@gmail.com", user.getEmail());
        Assertions.assertEquals("John Doe", user.getFullName());

        Mockito.verify(userRepository).save(user);
        Mockito.verify(securityUtil).checkPermission(userId);
    }

    @Test
    void updateUser_notFound_throwException() {
        UUID userId = UUID.randomUUID();

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        UpdateUserRequest request = new UpdateUserRequest();

        Assertions.assertThrows(BusinessException.class,
                () -> userService.updateUser(userId, request));
    }

    @Test
    void updateUser_usernameExists_throwException() {
        UUID userId = UUID.randomUUID();

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("newUser");

        User user = new User();
        user.setId(userId);
        user.setUsername("oldUser");

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        Mockito.when(userRepository.existsByUsername("newUser"))
                .thenReturn(true);

        Assertions.assertThrows(BusinessException.class,
                () -> userService.updateUser(userId, request));
    }

    @Test
    void updateUser_emailExists_throwException() {
        UUID userId = UUID.randomUUID();

        UpdateUserRequest request = new UpdateUserRequest();
        request.setEmail("new@gmail.com");

        User user = new User();
        user.setId(userId);
        user.setEmail("old@gmail.com");

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        Mockito.when(userRepository.existsByEmail("new@gmail.com"))
                .thenReturn(true);

        Assertions.assertThrows(BusinessException.class,
                () -> userService.updateUser(userId, request));
    }

    @Test
    void updateUser_sameValue_noChange() {
        UUID userId = UUID.randomUUID();

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("user");
        request.setEmail("user@gmail.com");

        User user = new User();
        user.setId(userId);
        user.setUsername("user");
        user.setEmail("user@gmail.com");

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        userService.updateUser(userId, request);

        Mockito.verify(userRepository, Mockito.never())
                .existsByUsername(Mockito.any());

        Mockito.verify(userRepository, Mockito.never())
                .existsByEmail(Mockito.any());
    }

    @Test
    void updateUser_onlyFullname() {
        UUID userId = UUID.randomUUID();

        UpdateUserRequest request = new UpdateUserRequest();
        request.setFullname("  New Name  ");

        User user = new User();
        user.setId(userId);
        user.setFullName("Old Name");

        Mockito.when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        userService.updateUser(userId, request);

        Assertions.assertEquals("New Name", user.getFullName());
        Mockito.verify(userRepository).save(user);
    }

    @Test
        void importUsers_success() {
        String csv = "email,username,password\n" +
                "test@gmail.com,user1,123";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "users.csv",
                "text/csv",
                csv.getBytes()
        );

        Mockito.when(userRepository.existsByUsername("user1"))
                .thenReturn(false);

        Mockito.when(passwordEncoder.encode("123"))
                .thenReturn("encoded");

        ImportUserResponse response = userService.importUsers(file);

        Assertions.assertEquals(1, response.getTotal());
        Assertions.assertEquals(1, response.getSuccess());
        Assertions.assertEquals(0, response.getFailed());

        Mockito.verify(userRepository).save(Mockito.any(User.class));
    }

    @Test
        void importUsers_missingField() {
        String csv = "email,username,password\n" +
                "test@gmail.com,,123"; // thiếu username

        MockMultipartFile file = new MockMultipartFile(
                "file", "users.csv", "text/csv", csv.getBytes()
        );

        ImportUserResponse response = userService.importUsers(file);

        Assertions.assertEquals(1, response.getTotal());
        Assertions.assertEquals(0, response.getSuccess());
        Assertions.assertEquals(1, response.getFailed());

        Assertions.assertFalse(response.getErrors().isEmpty());
    }

    @Test
        void importUsers_mixedRows() {
//        String csv = "email,username,password\n" +
//                "a@gmail.com,user1,123\n" +   // success
//                "b@gmail.com,user2,123\n" +   // duplicate
//                "c@gmail.com,,123";           // invalid

        String csv = """
            email,username,password
            a@gmail.com,user1,123
            b@gmail.com,user2,123
            c@gmail.com,,123""";

        MockMultipartFile file = new MockMultipartFile(
                "file", "users.csv", "text/csv", csv.getBytes()
        );

        Mockito.when(userRepository.existsByUsername("user1"))
                .thenReturn(false);

        Mockito.when(userRepository.existsByUsername("user2"))
                .thenReturn(true);

        Mockito.when(passwordEncoder.encode("123"))
                .thenReturn("encoded");

        ImportUserResponse response = userService.importUsers(file);

        Assertions.assertEquals(3, response.getTotal());
        Assertions.assertEquals(1, response.getSuccess());
        Assertions.assertEquals(2, response.getFailed());

        Assertions.assertEquals(2, response.getErrors().size());
    }

    @Test
        void importUsers_verifyPasswordEncoded() {
        String csv = "email,username,password\n" +
                "test@gmail.com,user1,123";

        MockMultipartFile file = new MockMultipartFile(
                "file", "users.csv", "text/csv", csv.getBytes()
        );

        Mockito.when(userRepository.existsByUsername("user1"))
                .thenReturn(false);

        Mockito.when(passwordEncoder.encode("123"))
                .thenReturn("encoded123");

        userService.importUsers(file);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        Mockito.verify(userRepository).save(captor.capture());

        User saved = captor.getValue();

        Assertions.assertEquals("encoded123", saved.getPassword());
    }

    @Test
        void importUsers_invalidFile_throwException() throws Exception {
        MultipartFile file = Mockito.mock(MultipartFile.class);

        Mockito.when(file.getInputStream())
                .thenThrow(new IOException());

        Assertions.assertThrows(BusinessException.class,
                () -> userService.importUsers(file));
    }
}
