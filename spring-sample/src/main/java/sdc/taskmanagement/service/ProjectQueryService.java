package sdc.taskmanagement.service;

import java.util.UUID;

import sdc.taskmanagement.dto.project.ProjectDetailData;
import sdc.taskmanagement.dto.project.ProjectSearchData;
import sdc.taskmanagement.dto.project.ProjectSearchRequest;

/**
 * Service contract for project read operations.
 * @version 1.0
 * @author Thanh
 */
public interface ProjectQueryService {

    ProjectDetailData getProjectById(UUID projectId);

    ProjectSearchData searchProjects(ProjectSearchRequest request);
}
