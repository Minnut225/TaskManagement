package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.dto.member.AddProjectMemberRequest;
import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.RemoveMemberRequest;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.dto.member.UpdateMemberRoleRequest;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.service.impl.ProjectMemberServiceImpl;

import java.util.Collections;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectMemberServiceImplTest {

    @Mock
    private ProjectMemberCommandService projectMemberCommandService;

    @Mock
    private ProjectMemberQueryService projectMemberQueryService;

    @InjectMocks
    private ProjectMemberServiceImpl projectMemberService;

    @Test
    void addProjectMember_shouldDelegateToCommandService() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        AddProjectMemberRequest request = new AddProjectMemberRequest(userId, ProjectMemberRole.MEMBER);
        ProjectMemberData response = new ProjectMemberData(UUID.randomUUID(), projectId, userId, ProjectMemberRole.MEMBER, null);

        when(projectMemberCommandService.addProjectMember(projectId, request)).thenReturn(response);

        ProjectMemberData result = projectMemberService.addProjectMember(projectId, request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void updateMemberRole_shouldDelegateToCommandService() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UpdateMemberRoleRequest request = new UpdateMemberRoleRequest(ProjectMemberRole.PROJECT_MANAGER);
        ProjectMemberData response = new ProjectMemberData(UUID.randomUUID(), projectId, userId, ProjectMemberRole.PROJECT_MANAGER, null);

        when(projectMemberCommandService.updateMemberRole(projectId, userId, request)).thenReturn(response);

        ProjectMemberData result = projectMemberService.updateMemberRole(projectId, userId, request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void removeMember_shouldDelegateToCommandService() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        RemoveMemberRequest request = new RemoveMemberRequest(UUID.randomUUID());

        projectMemberService.removeMember(projectId, userId, request);

        verify(projectMemberCommandService).removeMember(projectId, userId, request);
    }

    @Test
    void leaveProject_shouldDelegateToCommandService() {
        UUID projectId = UUID.randomUUID();

        projectMemberService.leaveProject(projectId);

        verify(projectMemberCommandService).leaveProject(projectId);
    }

    @Test
    void searchMembers_shouldDelegateToQueryService() {
        UUID projectId = UUID.randomUUID();
        SearchMembersRequest request = new SearchMembersRequest(null, null, null, null);
        SearchMembersResponse response = new SearchMembersResponse(Collections.emptyList(), null);

        when(projectMemberQueryService.searchMembers(projectId, request)).thenReturn(response);

        SearchMembersResponse result = projectMemberService.searchMembers(projectId, request);

        assertThat(result).isSameAs(response);
    }
}

