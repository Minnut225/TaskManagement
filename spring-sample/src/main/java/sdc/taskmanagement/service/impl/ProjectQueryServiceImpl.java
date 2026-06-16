package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.common.utils.PaginationHelper;
import sdc.taskmanagement.common.utils.SortHelper;
import sdc.taskmanagement.dto.project.ProjectDetailData;
import sdc.taskmanagement.dto.project.ProjectSearchData;
import sdc.taskmanagement.dto.project.ProjectSearchRequest;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.model.ProjectMapper;
import sdc.taskmanagement.model.ProjectSpecificationBuilder;
import sdc.taskmanagement.model.ProjectValidator;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.ProjectRepository;
import sdc.taskmanagement.service.ProjectQueryService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Implementation of project read operations.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class ProjectQueryServiceImpl implements ProjectQueryService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final Set<String> ALLOWED_SORT_BY = Set.of("name", "status", "createdAt", "updatedAt");

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SecurityUtil securityUtil;
    private final ProjectAccessValidator projectAccessValidator;
    private final ProjectMapper projectMapper;
    private final ProjectSpecificationBuilder specificationBuilder;
    private final ProjectValidator projectValidator;

    @Override
    public ProjectDetailData getProjectById(UUID projectId) {
        Project project = projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        List<ProjectMember> members = projectMemberRepository.findAllByProject_IdAndDeletedAtIsNull(projectId);
        return projectMapper.mapDetail(project, members);
    }

    @Override
    public ProjectSearchData searchProjects(ProjectSearchRequest request) {
        ProjectSearchRequest resolvedRequest = request == null ? new ProjectSearchRequest(null, null, null, null) : request;
        projectValidator.validateSearchRequest(resolvedRequest);

        int page = PaginationHelper.resolvePage(resolvedRequest.pagination(), DEFAULT_PAGE, ProjectErrorCode.PROJECT_INVALID_INPUT);
        int pageSize = PaginationHelper.resolvePageSize(resolvedRequest.pagination(), DEFAULT_PAGE_SIZE, ProjectErrorCode.PROJECT_INVALID_INPUT);
        Sort sort = buildSort(resolvedRequest);
        Pageable pageable = PageRequest.of(page - 1, pageSize, sort);

        UUID currentUserId = securityUtil.getCurrentUserIdFromToken();
        UserRole currentUserRole = securityUtil.getCurrentUserRoleFromToken();

        Specification<Project> specification = specificationBuilder.buildSpecification(resolvedRequest, currentUserId, currentUserRole);
        Page<Project> projectPage = projectRepository.findAll(specification, pageable);

        List<ProjectSearchData.Item> items = projectPage.getContent().stream()
                .map(projectMapper::mapItem)
                .toList();

        ResponsePagination pagination = PaginationHelper.buildResponsePagination(page, pageSize, projectPage);
        return new ProjectSearchData(items, pagination);
    }

    private Sort buildSort(ProjectSearchRequest request) {
        if (request.sort() == null || request.sort().sortBy() == null || request.sort().sortBy().isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }

        String sortBy = request.sort().sortBy();
        if (!ALLOWED_SORT_BY.contains(sortBy)) {
            throw new BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
        }

        Sort.Direction direction = SortHelper.resolveDirection(request.sort().sortOrder(), Sort.Direction.DESC, ProjectErrorCode.PROJECT_INVALID_INPUT);
        return Sort.by(direction, sortBy);
    }
}
