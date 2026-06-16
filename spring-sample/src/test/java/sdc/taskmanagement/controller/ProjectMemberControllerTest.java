package sdc.taskmanagement.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import sdc.taskmanagement.common.response.ApiResponse;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.dto.member.AddProjectMemberRequest;
import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.RemoveMemberRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.dto.member.UpdateMemberRoleRequest;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.service.ProjectMemberService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectMemberControllerTest {

    @Mock
    private ProjectMemberService projectMemberService;

    @InjectMocks
    private ProjectMemberController controller;

    @Test
    void addProjectMember_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        AddProjectMemberRequest request = new AddProjectMemberRequest(
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                ProjectMemberRole.MEMBER
        );
        ProjectMemberData expected = new ProjectMemberData(
                UUID.fromString("33333333-3333-3333-3333-333333333333"),
                projectId,
                UUID.fromString("22222222-2222-2222-2222-222222222222"),
                ProjectMemberRole.MEMBER,
                OffsetDateTime.parse("2026-04-01T08:00:00Z")
        );

        when(projectMemberService.addProjectMember(projectId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<ProjectMemberData>> response = controller.addProjectMember(projectId, request);

        verify(projectMemberService).addProjectMember(projectId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Add project member success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void updateMemberRole_shouldDelegateAndWrapResponse() {
        UUID projectId = UUID.fromString("44444444-4444-4444-4444-444444444444");
        UUID userId = UUID.fromString("55555555-5555-5555-5555-555555555555");
        UpdateMemberRoleRequest request = new UpdateMemberRoleRequest(ProjectMemberRole.PROJECT_MANAGER);
        ProjectMemberData expected = new ProjectMemberData(
                UUID.fromString("66666666-6666-6666-6666-666666666666"),
                projectId,
                userId,
                ProjectMemberRole.PROJECT_MANAGER,
                OffsetDateTime.parse("2026-04-01T08:00:00Z")
        );

        when(projectMemberService.updateMemberRole(projectId, userId, request)).thenReturn(expected);

        ResponseEntity<ApiResponse<ProjectMemberData>> response = controller.updateMemberRole(projectId, userId, request);

        verify(projectMemberService).updateMemberRole(projectId, userId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Update member role success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }

    @Test
    void removeMember_shouldDelegateAndReturnSuccessMessage() {
        UUID projectId = UUID.fromString("77777777-7777-7777-7777-777777777777");
        UUID userId = UUID.fromString("88888888-8888-8888-8888-888888888888");
        RemoveMemberRequest request = new RemoveMemberRequest(
                UUID.fromString("99999999-9999-9999-9999-999999999999")
        );

        ResponseEntity<ApiResponse<Void>> response = controller.removeMember(projectId, userId, request);

        verify(projectMemberService).removeMember(projectId, userId, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Remove member success");
        assertThat(response.getBody().getData()).isNull();
    }

    @Test
    void removeMember_shouldAllowNullRequestBody() {
        UUID projectId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        UUID userId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

        ResponseEntity<ApiResponse<Void>> response = controller.removeMember(projectId, userId, null);

        verify(projectMemberService).removeMember(projectId, userId, null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Remove member success");
        assertThat(response.getBody().getData()).isNull();
    }

    @Test
    void leaveProject_shouldDelegateAndReturnSuccessMessage() {
        UUID projectId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");

        ResponseEntity<ApiResponse<Void>> response = controller.leaveProject(projectId);

        verify(projectMemberService).leaveProject(projectId);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Leave project success");
        assertThat(response.getBody().getData()).isNull();
    }

    @Test
    void searchMembers_shouldAllowNullRequestAndWrapResponse() {
        UUID projectId = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
        SearchMembersResponse expected = new SearchMembersResponse(
                List.of(new SearchMembersResponse.Member(
                        "eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee",
                        "dddddddd-dddd-dddd-dddd-dddddddddddd",
                        "ffffffff-ffff-ffff-ffff-ffffffffffff",
                        "MEMBER",
                        "2026-04-01T08:00:00Z"
                )),
                new ResponsePagination(1, 10, 1, 1, false)
        );

        when(projectMemberService.searchMembers(projectId, null)).thenReturn(expected);

        ResponseEntity<ApiResponse<SearchMembersResponse>> response = controller.searchMembers(projectId, null);

        verify(projectMemberService).searchMembers(projectId, null);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Search members success");
        assertThat(response.getBody().getData()).isSameAs(expected);
    }
}
