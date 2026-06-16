package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.dto.project.ProjectCreateData;
import sdc.taskmanagement.dto.project.ProjectCreateRequest;
import sdc.taskmanagement.dto.project.ProjectDetailData;
import sdc.taskmanagement.dto.project.ProjectSearchData;
import sdc.taskmanagement.dto.project.ProjectSearchRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateData;
import sdc.taskmanagement.dto.project.ProjectUpdateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusData;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusRequest;
import sdc.taskmanagement.service.ProjectCommandService;
import sdc.taskmanagement.service.ProjectQueryService;
import sdc.taskmanagement.service.ProjectService;

import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Entry point for project service operations.
 * Delegates write and read requests to dedicated service components.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectCommandService projectCommandService;
    private final ProjectQueryService projectQueryService;

    @Override
    public ProjectCreateData createProject(ProjectCreateRequest request) {
        return projectCommandService.createProject(request);
    }

    @Override
    public ProjectUpdateData updateProject(UUID projectId, ProjectUpdateRequest request) {
        return projectCommandService.updateProject(projectId, request);
    }

    @Override
    public ProjectUpdateStatusData updateProjectStatus(UUID projectId, ProjectUpdateStatusRequest request) {
        return projectCommandService.updateProjectStatus(projectId, request);
    }

    @Override
    public void deleteProject(UUID projectId) {
        projectCommandService.deleteProject(projectId);
    }

    @Override
    public ProjectDetailData getProjectById(UUID projectId) {
        return projectQueryService.getProjectById(projectId);
    }

    @Override
    public ProjectSearchData searchProjects(ProjectSearchRequest request) {
        return projectQueryService.searchProjects(request);
    }
}

