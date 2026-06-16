package sdc.taskmanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.TaskErrorCode;
import sdc.taskmanagement.common.security.JwtService;
import sdc.taskmanagement.dto.comment.CommentDTO;
import sdc.taskmanagement.dto.comment.CommentRequest;
import sdc.taskmanagement.dto.comment.CommentResponse;
import sdc.taskmanagement.dto.label.LabelData;
import sdc.taskmanagement.dto.task.*;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentDTO;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelAssignmentRequest;
import sdc.taskmanagement.dto.task.tasklabel.TaskLabelUnassignRequest;
import sdc.taskmanagement.service.CommentService;
import sdc.taskmanagement.service.TaskService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(sdc.taskmanagement.controller.TaskController.class)
@AutoConfigureMockMvc(addFilters = false)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TaskService taskService;

    @MockBean
    private CommentService commentService;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JwtService jwtService;

    @Test
    void getDetail_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();

        TaskDetailResponse mockResponse = new TaskDetailResponse();
        mockResponse.setId(taskId);
        mockResponse.setTitle("Test Task");

        when(taskService.getDetail(taskId)).thenReturn(mockResponse);

        // when & then
        mockMvc.perform(get("/api/v1/tasks/{taskId}", taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Get task detail success"))
                .andExpect(jsonPath("$.data.id").value(taskId.toString()))
                .andExpect(jsonPath("$.data.title").value("Test Task"));

        verify(taskService).getDetail(taskId);
    }

    @Test
    void getDetail_notFound() throws Exception {
        UUID taskId = UUID.randomUUID();

        when(taskService.getDetail(taskId))
                .thenThrow(new BusinessException(TaskErrorCode.NOT_FOUND));

        mockMvc.perform(get("/api/v1/tasks/{taskId}", taskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();

        TaskRequest request = new TaskRequest();
        request.setTitle("Updated Task");
        request.setDescription("Updated description");

        TaskResponse mockResponse = new TaskResponse();
        mockResponse.setId(taskId);
        mockResponse.setTitle("Updated Task");
        mockResponse.setDescription("Updated description");

        when(taskService.update(eq(taskId), any(TaskRequest.class)))
                .thenReturn(mockResponse);

        // when & then
        mockMvc.perform(put("/api/v1/tasks/{taskId}", taskId) //
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Update task success"))
                .andExpect(jsonPath("$.data.id").value(taskId.toString()))
                .andExpect(jsonPath("$.data.title").value("Updated Task"))
                .andExpect(jsonPath("$.data.description").value("Updated description"));

        verify(taskService).update(eq(taskId), any(TaskRequest.class));
    }

    @Test
    void update_notFound() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();

        TaskRequest request = new TaskRequest();
        request.setTitle("Updated Task");

        when(taskService.update(eq(taskId), any(TaskRequest.class)))
                .thenThrow(new BusinessException(TaskErrorCode.NOT_FOUND));

        // when & then
        mockMvc.perform(put("/api/v1/tasks/{taskId}", taskId) // ⚠️ hoặc patch tùy controller
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print()) // 🔥 debug response
                .andExpect(status().isNotFound());

        verify(taskService).update(eq(taskId), any(TaskRequest.class));
    }

    @Test
    void delete_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();

        doNothing().when(taskService).delete(taskId);

        // when & then
        mockMvc.perform(delete("/api/v1/tasks/{taskId}", taskId))
                .andDo(print()) // 🔥 xem response thật
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Delete task success"))
                .andExpect(jsonPath("$.data").doesNotExist());
        // hoặc .isEmpty() tùy ResponseBuilder của bạn

        verify(taskService).delete(taskId);
    }

    @Test
    void delete_notFound() throws Exception {
        UUID taskId = UUID.randomUUID();

        doThrow(new BusinessException(TaskErrorCode.NOT_FOUND))
                .when(taskService).delete(taskId);

        mockMvc.perform(delete("/api/v1/tasks/{taskId}", taskId))
                .andExpect(status().isNotFound());
    }

    @Test
    void getTaskAssignments_success() throws Exception {

        // GIVEN
        UUID taskId = UUID.randomUUID();

        TaskAssignmentResponse response = new TaskAssignmentResponse();
        // set fields nếu có
        // response.set...

        when(taskService.getTaskAssignments(taskId))
                .thenReturn(response);

        // WHEN + THEN
        mockMvc.perform(get("/api/v1/tasks/{taskId}/assignments", taskId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Get task assignments success"))
                .andExpect(jsonPath("$.data").exists());

        verify(taskService).getTaskAssignments(taskId);
    }

    @Test
    void getTaskAssignments_fail_notFound() throws Exception {

        UUID taskId = UUID.randomUUID();

        when(taskService.getTaskAssignments(taskId))
                .thenThrow(new BusinessException(TaskErrorCode.NOT_FOUND));

        mockMvc.perform(get("/api/v1/tasks/{taskId}/assignments", taskId))
                .andExpect(status().isNotFound());

        verify(taskService).getTaskAssignments(taskId);
    }

    @Test
    void createAssignment_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();
        UUID projectMemberId = UUID.randomUUID();

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(projectMemberId);

        TaskAssignmentDTO mockResponse = new TaskAssignmentDTO();
        mockResponse.setTaskId(taskId);
        mockResponse.setProjectMemberId(projectMemberId);

        when(taskService.createAssignment(eq(taskId), any(TaskAssignmentRequest.class)))
                .thenReturn(mockResponse);

        // when & then
        mockMvc.perform(post("/api/v1/tasks/{taskId}/assignments", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Assign member to task success"))
                .andExpect(jsonPath("$.data.taskId").value(taskId.toString()))
                .andExpect(jsonPath("$.data.projectMemberId").value(projectMemberId.toString()));

        verify(taskService).createAssignment(eq(taskId), any(TaskAssignmentRequest.class));
    }

    @Test
    void createAssignment_notFound() throws Exception {
        UUID taskId = UUID.randomUUID();

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(UUID.randomUUID());

        when(taskService.createAssignment(eq(taskId), any(TaskAssignmentRequest.class)))
                .thenThrow(new BusinessException(TaskErrorCode.NOT_FOUND));

        mockMvc.perform(post("/api/v1/tasks/{taskId}/assignments", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));
    }

    @Test
    void updateAssignment_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();
        UUID projectMemberId = UUID.randomUUID();

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(projectMemberId);

        TaskAssignmentDTO mockResponse = new TaskAssignmentDTO();
        mockResponse.setTaskId(taskId);
        mockResponse.setProjectMemberId(projectMemberId);

        when(taskService.updateAssignment(eq(taskId), any(TaskAssignmentRequest.class)))
                .thenReturn(mockResponse);

        // when & then
        mockMvc.perform(put("/api/v1/tasks/{taskId}/assignments", taskId) // ⚠️ match ApiPaths
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Update assignment success"))
                .andExpect(jsonPath("$.data.taskId").value(taskId.toString()))
                .andExpect(jsonPath("$.data.projectMemberId").value(projectMemberId.toString()));

        verify(taskService).updateAssignment(eq(taskId), any(TaskAssignmentRequest.class));
    }

    @Test
    void updateAssignment_notFound() throws Exception {
        UUID taskId = UUID.randomUUID();

        TaskAssignmentRequest request = new TaskAssignmentRequest();
        request.setProjectMemberId(UUID.randomUUID());

        when(taskService.updateAssignment(eq(taskId), any(TaskAssignmentRequest.class)))
                .thenThrow(new BusinessException(TaskErrorCode.NOT_FOUND));

        mockMvc.perform(put("/api/v1/tasks/{taskId}/assignments", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));
    }

    @Test
    void deleteAssignment_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();
        UUID projectMemberId = UUID.randomUUID();

        DeleteTaskAssignmentRequest request = new DeleteTaskAssignmentRequest();
        request.setTaskId(taskId);
        request.setProjectMemberId(projectMemberId);

        doNothing().when(taskService).deleteAssignment(taskId, projectMemberId);

        // when & then
        mockMvc.perform(delete("/api/v1/tasks/assignments") // ⚠️ sửa đúng ApiPaths
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Unassign member success"));

        verify(taskService).deleteAssignment(taskId, projectMemberId);
    }

    @Test
    void deleteAssignment_notFound() throws Exception {
        UUID taskId = UUID.randomUUID();
        UUID projectMemberId = UUID.randomUUID();

        DeleteTaskAssignmentRequest request = new DeleteTaskAssignmentRequest();
        request.setTaskId(taskId);
        request.setProjectMemberId(projectMemberId);

        doThrow(new BusinessException(TaskErrorCode.NOT_FOUND_ASSIGNMENT))
                .when(taskService).deleteAssignment(taskId, projectMemberId);

        mockMvc.perform(delete("/api/v1/tasks/assignments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task assignment not found"));
    }

    @Test
    void assignLabel_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        TaskLabelAssignmentRequest request = new TaskLabelAssignmentRequest(labelId);

        TaskLabelAssignmentDTO mockResponse = new TaskLabelAssignmentDTO();
        mockResponse.setTaskId(taskId);
        mockResponse.setLabelId(labelId);

        when(taskService.assignLabel(eq(taskId), any(TaskLabelAssignmentRequest.class)))
                .thenReturn(mockResponse);

        // when & then
        mockMvc.perform(post("/api/v1/tasks/{taskId}/labels", taskId) // ⚠️ sửa đúng ApiPaths
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Assign label to task success"))
                .andExpect(jsonPath("$.data.taskId").value(taskId.toString()))
                .andExpect(jsonPath("$.data.labelId").value(labelId.toString()));

        verify(taskService).assignLabel(eq(taskId), any(TaskLabelAssignmentRequest.class));
    }

    @Test
    void assignLabel_notFound() throws Exception {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        TaskLabelAssignmentRequest request = new TaskLabelAssignmentRequest(labelId);

        when(taskService.assignLabel(eq(taskId), any(TaskLabelAssignmentRequest.class)))
                .thenThrow(new BusinessException(TaskErrorCode.NOT_FOUND_LABEL));

        mockMvc.perform(post("/api/v1/tasks/{taskId}/labels", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task label not found"));
    }

    @Test
    void unassignLabel_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        TaskLabelUnassignRequest request = new TaskLabelUnassignRequest(labelId);

        doNothing().when(taskService).unassignLabel(eq(taskId), any(TaskLabelUnassignRequest.class));

        // when & then
        mockMvc.perform(delete("/api/v1/tasks/{taskId}/labels", taskId) // ⚠️ confirm ApiPaths
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Unassign label from task success"));

        verify(taskService).unassignLabel(eq(taskId), any(TaskLabelUnassignRequest.class));
    }

    @Test
    void unassignLabel_notFound() throws Exception {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        TaskLabelUnassignRequest request = new TaskLabelUnassignRequest(labelId);

        doThrow(new BusinessException(TaskErrorCode.NOT_FOUND_LABEL))
                .when(taskService).unassignLabel(eq(taskId), any(TaskLabelUnassignRequest.class));

        mockMvc.perform(delete("/api/v1/tasks/{taskId}/labels", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task label not found"));
    }

    @Test
    void createComment_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();

        CommentRequest request = new CommentRequest();
        request.setContent("Test comment");

        CommentResponse mockResponse = new CommentResponse();
        mockResponse.setId(UUID.randomUUID());
        mockResponse.setTaskId(taskId);
        mockResponse.setContent("Test comment");

        when(commentService.createComment(eq(taskId), any(CommentRequest.class)))
                .thenReturn(mockResponse);

        // when & then
        mockMvc.perform(post("/api/v1/tasks/{taskId}/comments", taskId) // ⚠️ sửa đúng ApiPaths
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Create comment success"))
                .andExpect(jsonPath("$.data.id").value(mockResponse.getId().toString()))
                .andExpect(jsonPath("$.data.taskId").value(taskId.toString()))
                .andExpect(jsonPath("$.data.content").value("Test comment"));

        verify(commentService).createComment(eq(taskId), any(CommentRequest.class));
    }

    @Test
    void createComment_notFound() throws Exception {
        UUID taskId = UUID.randomUUID();

        CommentRequest request = new CommentRequest();
        request.setContent("Test comment");

        when(commentService.createComment(eq(taskId), any(CommentRequest.class)))
                .thenThrow(new BusinessException(TaskErrorCode.NOT_FOUND));

        mockMvc.perform(post("/api/v1/tasks/{taskId}/comments", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));
    }

    @Test
    void getCommentsByTaskId_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();

        CommentDTO c1 = new CommentDTO();
        c1.setId(UUID.randomUUID());
        c1.setContent("Comment 1");
        c1.setCreatedBy("user1");
        c1.setCreatedAt(OffsetDateTime.now());

        CommentDTO c2 = new CommentDTO();
        c2.setId(UUID.randomUUID());
        c2.setContent("Comment 2");
        c2.setCreatedBy("user2");
        c2.setCreatedAt(OffsetDateTime.now());

        List<CommentDTO> mockResponse = List.of(c1, c2);

        when(commentService.getCommentsByTaskId(taskId))
                .thenReturn(mockResponse);

        // when & then
        mockMvc.perform(get("/api/v1/tasks/{taskId}/comments", taskId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Get comments success"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].content").value("Comment 1"))
                .andExpect(jsonPath("$.data[0].createdBy").value("user1"))
                .andExpect(jsonPath("$.data[1].content").value("Comment 2"))
                .andExpect(jsonPath("$.data[1].createdBy").value("user2"));

        verify(commentService).getCommentsByTaskId(taskId);
    }

    @Test
    void getLabelsByTaskId_success() throws Exception {
        // given
        UUID taskId = UUID.randomUUID();

        LabelData l1 = LabelData.builder()
                .id(UUID.randomUUID())
                .name("bug")
                .colorCode("#FF0000")
                .createdAt(OffsetDateTime.now())
                .build();

        LabelData l2 = LabelData.builder()
                .id(UUID.randomUUID())
                .name("feature")
                .colorCode("#00FF00")
                .createdAt(OffsetDateTime.now())
                .build();

        List<LabelData> mockResponse = List.of(l1, l2);

        when(taskService.getLabelsByTaskId(taskId))
                .thenReturn(mockResponse);

        // when & then
        mockMvc.perform(get("/api/v1/tasks/{taskId}/labels", taskId))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Get labels success"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].name").value("bug"))
                .andExpect(jsonPath("$.data[0].colorCode").value("#FF0000"))
                .andExpect(jsonPath("$.data[0].id").isNotEmpty())
                .andExpect(jsonPath("$.data[0].createdAt").exists());

        verify(taskService).getLabelsByTaskId(taskId);
    }


}
