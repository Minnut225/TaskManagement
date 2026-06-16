package sdc.taskmanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.common.security.JwtService;
import sdc.taskmanagement.service.impl.UserServiceImpl;
import sdc.taskmanagement.common.validation.JsonSchemaValidator;
import sdc.taskmanagement.dto.user.*;

import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(sdc.taskmanagement.controller.UserController.class)
@AutoConfigureMockMvc(addFilters = false) // ✅ disable security
@Import({ JsonSchemaValidator.class }) // ✅ để chạy schema validation
class UserControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockBean
        private UserServiceImpl userService;

        @MockBean
        private JwtService jwtService;

        @Autowired
        private ObjectMapper objectMapper;

        @Test
        void search_success_withData() throws Exception {
                // given
                UserSearchRequest request = new UserSearchRequest();

                UserSearchResponse.UserItem item = UserSearchResponse.UserItem.builder()
                                .id(UUID.randomUUID())
                                .username("user1")
                                .email("user1@gmail.com")
                                .build();

                UserSearchResponse.Pagination pagination = UserSearchResponse.Pagination.builder()
                                .page(1)
                                .pageSize(10)
                                .total(1)
                                .totalPages(1)
                                .hasNext(false)
                                .build();

                UserSearchResponse mockResponse = new UserSearchResponse();
                mockResponse.setItems(List.of(item));
                mockResponse.setPagination(pagination);

                Mockito.when(userService.search(Mockito.any()))
                                .thenReturn(mockResponse);

                // when + then
                mockMvc.perform(post("/api/v1/users/search")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.message").value("Get users success"))

                                // 🔥 verify items
                                .andExpect(jsonPath("$.data.items[0].username").value("user1"))
                                .andExpect(jsonPath("$.data.items[0].email").value("user1@gmail.com"))

                                // 🔥 verify pagination
                                .andExpect(jsonPath("$.data.pagination.page").value(1))
                                .andExpect(jsonPath("$.data.pagination.pageSize").value(10))
                                .andExpect(jsonPath("$.data.pagination.total").value(1))
                                .andExpect(jsonPath("$.data.pagination.totalPages").value(1))
                                .andExpect(jsonPath("$.data.pagination.hasNext").value(false));
        }

        @Test
        void search_emptyResult() throws Exception {
                UserSearchRequest request = new UserSearchRequest();

                UserSearchResponse.Pagination pagination = UserSearchResponse.Pagination.builder()
                                .page(1)
                                .pageSize(10)
                                .total(0)
                                .totalPages(0)
                                .hasNext(false)
                                .build();

                UserSearchResponse mockResponse = new UserSearchResponse();
                mockResponse.setItems(List.of()); // 👈 empty list
                mockResponse.setPagination(pagination);

                Mockito.when(userService.search(Mockito.any()))
                                .thenReturn(mockResponse);

                mockMvc.perform(post("/api/v1/users/search")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.items").isEmpty())
                                .andExpect(jsonPath("$.data.pagination.total").value(0));
        }

        @Test
        void search_multipleUsers() throws Exception {
                UserSearchRequest request = new UserSearchRequest();

                List<UserSearchResponse.UserItem> items = List.of(
                                UserSearchResponse.UserItem.builder()
                                                .id(UUID.randomUUID())
                                                .username("user1")
                                                .email("u1@gmail.com")
                                                .build(),
                                UserSearchResponse.UserItem.builder()
                                                .id(UUID.randomUUID())
                                                .username("user2")
                                                .email("u2@gmail.com")
                                                .build());

                UserSearchResponse.Pagination pagination = UserSearchResponse.Pagination.builder()
                                .page(1)
                                .pageSize(10)
                                .total(2)
                                .totalPages(1)
                                .hasNext(false)
                                .build();

                UserSearchResponse response = new UserSearchResponse();
                response.setItems(items);
                response.setPagination(pagination);

                Mockito.when(userService.search(Mockito.any()))
                                .thenReturn(response);

                mockMvc.perform(post("/api/v1/users/search")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.data.items.length()").value(2));
        }

        @Test
        void updateUser_success() throws Exception {
                UUID userId = UUID.randomUUID();

                UpdateUserRequest request = new UpdateUserRequest();
                request.setUsername("updatedUser");
                request.setEmail("updated@gmail.com");

                UpdateUserResponse response = new UpdateUserResponse();
                response.setFullName("updatedUser");
                response.setEmail("updated@gmail.com");

                Mockito.when(userService.updateUser(Mockito.eq(userId), Mockito.any()))
                                .thenReturn(response);

                mockMvc.perform(put("/api/v1/users/" + userId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.message").value("Update user success"))
                                .andExpect(jsonPath("$.data.fullName").value("updatedUser"))
                                .andExpect(jsonPath("$.data.email").value("updated@gmail.com"));
        }

        @Test
        void updateUser_notFound() throws Exception {
                UUID userId = UUID.randomUUID();

                UpdateUserRequest request = new UpdateUserRequest();
                request.setUsername("user");

                Mockito.when(userService.updateUser(Mockito.eq(userId), Mockito.any()))
                                .thenThrow(new BusinessException(UserErrorCode.NOT_FOUND));

                mockMvc.perform(put("/api/v1/users/" + userId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isNotFound());
        }

        @Test
        void updateUser_conflict() throws Exception {
                UUID userId = UUID.randomUUID();

                UpdateUserRequest request = new UpdateUserRequest();
                request.setUsername("duplicate");

                Mockito.when(userService.updateUser(Mockito.eq(userId), Mockito.any()))
                                .thenThrow(new BusinessException(UserErrorCode.USERNAME_EXISTS));

                mockMvc.perform(put("/api/v1/users/" + userId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request)))
                                .andExpect(status().isConflict());
        }

        @Test
        void importUsers_success() throws Exception {
                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "users.csv",
                                "text/csv",
                                "username,email\nuser1,test@gmail.com".getBytes());

                ImportUserResponse response = new ImportUserResponse();
                response.setTotal(1);

                Mockito.when(userService.importUsers(Mockito.any()))
                                .thenReturn(response);

                mockMvc.perform(multipart("/api/v1/users/import")
                                .file(file))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.message").value("Import completed"))
                                .andExpect(jsonPath("$.data.total").value(1));
        }

        @Test
        void importUsers_internalError() throws Exception {
                MockMultipartFile file = new MockMultipartFile(
                                "file",
                                "users.csv",
                                "text/csv",
                                "data".getBytes());

                Mockito.when(userService.importUsers(Mockito.any()))
                                .thenThrow(new RuntimeException("error"));

                mockMvc.perform(multipart("/api/v1/users/import")
                                .file(file))
                                .andExpect(status().isInternalServerError());
        }

        @Test
        void getUserById_success() throws Exception {
                UUID userId = UUID.randomUUID();

                UserDetailResponse response = new UserDetailResponse();
                response.setId(userId);
                response.setUsername("john");

                Mockito.when(userService.getUserById(userId))
                                .thenReturn(response);

                mockMvc.perform(get("/api/v1/users/{userId}", userId))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.message").value("Get user success"))
                                .andExpect(jsonPath("$.data.id").value(userId.toString()))
                                .andExpect(jsonPath("$.data.username").value("john"));

                Mockito.verify(userService).getUserById(userId);
        }

        @Test
        void getUserById_notFound() throws Exception {
                UUID userId = UUID.randomUUID();

                Mockito.when(userService.getUserById(userId))
                                .thenThrow(new BusinessException(UserErrorCode.NOT_FOUND));

                mockMvc.perform(get("/api/v1/users/{userId}", userId))
                                .andExpect(status().isNotFound());

                Mockito.verify(userService).getUserById(userId);
        }
}
