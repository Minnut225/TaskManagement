package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.common.utils.PaginationHelper;
import sdc.taskmanagement.common.utils.SortHelper;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.model.ProjectMemberMapper;
import sdc.taskmanagement.model.ProjectMemberSpecificationBuilder;
import sdc.taskmanagement.model.ProjectMemberValidator;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.service.ProjectMemberQueryService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Service implementation for project member search operations.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class ProjectMemberQueryServiceImpl implements ProjectMemberQueryService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final Set<String> ALLOWED_SORT_BY = Set.of("username", "joinedAt", "role");

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectMemberSpecificationBuilder specificationBuilder;
    private final ProjectMemberValidator projectMemberValidator;
    private final ProjectMemberMapper projectMemberMapper;
    private final ProjectAccessValidator projectAccessValidator;

    @Override
    public SearchMembersResponse searchMembers(UUID projectId, SearchMembersRequest request) {
        projectAccessValidator.ensureProjectExists(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);
        projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId, ProjectErrorCode.PROJECT_ACCESS_DENIED);

        SearchMembersRequest requestValue = request == null
                ? new SearchMembersRequest(null, null, null, null)
                : request;

        projectMemberValidator.validateSearchRequest(requestValue);

        int page = PaginationHelper.resolvePage(requestValue.pagination(), DEFAULT_PAGE, ProjectErrorCode.PROJECT_INVALID_INPUT);
        int pageSize = PaginationHelper.resolvePageSize(requestValue.pagination(), DEFAULT_PAGE_SIZE, ProjectErrorCode.PROJECT_INVALID_INPUT);
        Pageable pageable = PageRequest.of(page - 1, pageSize, buildSort(requestValue));
        Specification<ProjectMember> specification = specificationBuilder.buildSpecification(projectId, requestValue);

        Page<ProjectMember> memberPage = projectMemberRepository.findAll(specification, pageable);
        List<SearchMembersResponse.Member> items = memberPage.getContent()
                .stream()
                .map(projectMemberMapper::mapSearchItem)
                .toList();

        ResponsePagination pagination = PaginationHelper.buildResponsePagination(page, pageSize, memberPage);

        return new SearchMembersResponse(items, pagination);
    }

    private Sort buildSort(SearchMembersRequest request) {
        if (request.sort() == null || !StringUtils.hasText(request.sort().sortBy())) {
            return Sort.by(Sort.Direction.DESC, "joinedAt");
        }

        String sortBy = request.sort().sortBy();
        if (!ALLOWED_SORT_BY.contains(sortBy)) {
            throw new sdc.taskmanagement.common.exception.BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
        }

        Sort.Direction direction = SortHelper.resolveDirection(
                request.sort().sortOrder(),
                Sort.Direction.DESC,
                ProjectErrorCode.PROJECT_INVALID_INPUT
        );

        if ("username".equals(sortBy)) {
            return Sort.by(direction, "user.username");
        }

        return Sort.by(direction, sortBy);
    }
}
