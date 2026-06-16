package sdc.taskmanagement.service;

import java.util.UUID;

import sdc.taskmanagement.dto.project.ProjectCreateData;
import sdc.taskmanagement.dto.project.ProjectCreateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateData;
import sdc.taskmanagement.dto.project.ProjectUpdateRequest;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusData;
import sdc.taskmanagement.dto.project.ProjectUpdateStatusRequest;

/**
 * Service contract for project write operations.
 * @version 1.0
 * @author Thanh
 */
public interface ProjectCommandService {

    ProjectCreateData createProject(ProjectCreateRequest request);

    ProjectUpdateData updateProject(UUID projectId, ProjectUpdateRequest request);

    ProjectUpdateStatusData updateProjectStatus(UUID projectId, ProjectUpdateStatusRequest request);

    void deleteProject(UUID projectId);
}
