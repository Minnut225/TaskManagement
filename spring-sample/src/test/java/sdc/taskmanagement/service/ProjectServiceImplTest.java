package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.dto.project.*;
import sdc.taskmanagement.enums.ProjectStatus;
import sdc.taskmanagement.service.impl.ProjectServiceImpl;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceImplTest {

    @Mock
    private ProjectCommandService projectCommandService;

    @Mock
    private ProjectQueryService projectQueryService;

    @InjectMocks
    private ProjectServiceImpl projectService;

    @Test
    void createProject_shouldDelegateToCommandService() {
        ProjectCreateRequest request = new ProjectCreateRequest("Project A", "Description", null);
        ProjectCreateData response = new ProjectCreateData(UUID.randomUUID(), "Project A", "Description", null, null);

        when(projectCommandService.createProject(request)).thenReturn(response);

        ProjectCreateData result = projectService.createProject(request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void updateProject_shouldDelegateToCommandService() {
        UUID projectId = UUID.randomUUID();

        ProjectUpdateRequest request = new ProjectUpdateRequest("update", null, ProjectStatus.IN_PROGRESS);
        ProjectUpdateData response = new ProjectUpdateData(projectId, "Update", null, ProjectStatus.IN_PROGRESS, null, null);

        when(projectCommandService.updateProject(projectId, request)).thenReturn(response);

        ProjectUpdateData result = projectService.updateProject(projectId, request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void updateProject_updateProjectStatus_shouldDelegateToCommandService() {
        UUID projectId = UUID.randomUUID();
        ProjectUpdateStatusRequest request = new ProjectUpdateStatusRequest(ProjectStatus.DONE);
        ProjectUpdateStatusData response = new ProjectUpdateStatusData(projectId, ProjectStatus.DONE);

        when(projectCommandService.updateProjectStatus(projectId, request)).thenReturn(response);

        ProjectUpdateStatusData result = projectService.updateProjectStatus(projectId, request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void deleteProject_shouldDelegateToCommandService() {
        UUID projectId = UUID.randomUUID();

        projectService.deleteProject(projectId);

        verify(projectCommandService, times(1)).deleteProject(projectId);
    }

    @Test
    void searchProjects_shouldDelegateToQueryService() {
        ProjectSearchRequest request = new ProjectSearchRequest("infra", null, null, null);
        ProjectSearchData response = new ProjectSearchData(java.util.Collections.emptyList(), null);

        when(projectQueryService.searchProjects(request)).thenReturn(response);

        ProjectSearchData result = projectService.searchProjects(request);

        assertThat(result).isSameAs(response);
    }

    @Test
    void getProjectById_shouldDelegateToQueryService() {
        UUID projectId = UUID.randomUUID();
        ProjectDetailData response = new ProjectDetailData(projectId, "Name", "Description", null, null, null, java.util.Collections.emptyList());

        when(projectQueryService.getProjectById(projectId)).thenReturn(response);

        ProjectDetailData result = projectService.getProjectById(projectId);

        assertThat(result).isSameAs(response);
    }
}


