package tma.sample.service.project;

import tma.sample.dto.project.ProjectDetailData;
import tma.sample.dto.project.ProjectSearchData;
import tma.sample.dto.project.ProjectSearchRequest;

import java.util.UUID;

/**
 * Service contract for project-related business operations.
 * @version 1.0
 * @author Thanh
 */
public interface ProjectService {

    /**
     * <PRE>
     * 1.Function name:
     *    searchProjects
     *
     * 2.The outline:
     *         Search projects by request criteria.
     *
     * 3.Function explanation:
     *         - Receive search request from controller layer.
     *         - Process project search business logic in implementation layer.
     *         - Return search result DTO.
     *
     * 4.Remark:
     *         This is a service contract method.
     *
     * </PRE>
     * @param request project search request
     * @return project search result data
     */
    ProjectSearchData searchProjects(ProjectSearchRequest request);

    /**
     * <PRE>
     * 1.Function name:
     *    getProjectById
     *
     * 2.The outline:
     *         Get project detail by project id.
     *
     * 3.Function explanation:
     *         - Receive project id from controller layer.
     *         - Validate access and fetch project in implementation layer.
     *         - Return project detail DTO.
     *
     * 4.Remark:
     *         This is a service contract method.
     *
     * </PRE>
     * @param projectId target project id
     * @return project detail data
     * @exception tma.sample.common.exception.BusinessException when project is not found or access is denied
     */
    ProjectDetailData getProjectById(UUID projectId);
}

