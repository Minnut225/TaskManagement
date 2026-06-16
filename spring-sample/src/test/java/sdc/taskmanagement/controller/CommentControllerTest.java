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
import sdc.taskmanagement.dto.comment.CommentRequest;
import sdc.taskmanagement.dto.comment.CommentResponse;
import sdc.taskmanagement.service.CommentService;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(sdc.taskmanagement.controller.CommentController.class)
@AutoConfigureMockMvc(addFilters = false)
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CommentService commentService;

    @MockBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void updateComment_success() throws Exception {
        // given
        UUID commentId = UUID.randomUUID();

        CommentRequest request = new CommentRequest();
        request.setContent("Updated comment");

        CommentResponse mockResponse = new CommentResponse();
        mockResponse.setId(commentId);
        mockResponse.setTaskId(UUID.randomUUID());
        mockResponse.setContent("Updated comment");

        when(commentService.updateComment(eq(commentId), any(CommentRequest.class)))
                .thenReturn(mockResponse);

        // when & then
        mockMvc.perform(put("/api/v1/comments/{commentId}", commentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Update comment success"))
                .andExpect(jsonPath("$.data.id").value(commentId.toString()))
                .andExpect(jsonPath("$.data.content").value("Updated comment"))
                .andExpect(jsonPath("$.data.taskId").exists());

        verify(commentService).updateComment(eq(commentId), any(CommentRequest.class));
    }

    @Test
    void updateComment_notFound() throws Exception {
        UUID commentId = UUID.randomUUID();

        CommentRequest request = new CommentRequest();
        request.setContent("Updated comment");

        when(commentService.updateComment(eq(commentId), any(CommentRequest.class)))
                .thenThrow(new BusinessException(TaskErrorCode.NOT_FOUND_COMMENT));

        mockMvc.perform(put("/api/v1/comments/{commentId}", commentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Comment not found"));
    }
}
