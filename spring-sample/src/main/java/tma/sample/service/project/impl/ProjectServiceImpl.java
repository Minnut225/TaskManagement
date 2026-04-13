package tma.sample.service.project.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import tma.sample.common.enums.ProjectMemberRole;
import tma.sample.common.enums.UserRole;
import tma.sample.common.exception.BusinessException;
import tma.sample.common.exception.prooject.ProjectErrorCode;
import tma.sample.common.security.SecurityUtil;
import tma.sample.dto.common.ResponsePagination;
import tma.sample.dto.common.UserSummary;
import tma.sample.dto.project.ProjectDetailData;
import tma.sample.dto.project.ProjectSearchData;
import tma.sample.dto.project.ProjectSearchRequest;
import tma.sample.entity.Project;
import tma.sample.entity.ProjectMember;
import tma.sample.entity.User;
import tma.sample.repository.ProjectMemberRepository;
import tma.sample.repository.ProjectRepository;
import tma.sample.service.project.ProjectService;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Implements project search business logic with filtering, pagination, and sorting.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final Set<String> ALLOWED_SORT_BY = Set.of("name", "status", "createdAt", "updatedAt");

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SecurityUtil securityUtil;

    /**
     * <PRE>
     * 1.Function name:
     *    getProjectById
     *
     * 2.The outline:
     *         Get project detail by id with role-based access control.
     *
     * 3.Function explanation:
     *         - Load project by id and ensure it is not soft-deleted.
     *         - Read current user role from token.
     *         - For non-admin user, validate PROJECT_MANAGER membership.
     *         - Map entity to detail DTO and return result.
     *
     * 4.Remark:
     *         USER role can access only projects they manage.
     *
     * </PRE>
     * @param projectId target project id
     * @return project detail data
     * @exception BusinessException when project is not found or access is denied
     */
    @Override
    public ProjectDetailData getProjectById(UUID projectId) {
        Project project = projectRepository.findByIdAndDeletedAtIsNull(projectId)
                .orElseThrow(() -> new BusinessException(ProjectErrorCode.PROJECT_NOT_FOUND));

        UserRole currentUserRole = securityUtil.getCurrentUserRoleFromToken();
        if (currentUserRole != UserRole.ADMIN) {
            UUID currentUserId = securityUtil.getCurrentUserIdFromToken();
            boolean hasAccess = projectMemberRepository
                    .existsByProject_IdAndUser_IdAndRoleAndDeletedAtIsNull(project.getId(), currentUserId, ProjectMemberRole.PROJECT_MANAGER);

            if (!hasAccess) {
                throw new BusinessException(ProjectErrorCode.PROJECT_ACCESS_DENIED);
            }
        }

        return mapDetail(project);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    searchProjects
     *
     * 2.The outline:
     *         Search projects with filter, pagination, and sorting options.
     *
     * 3.Function explanation:
     *         - Normalize request when null.
     *         - Validate date range and pagination/sort conditions.
     *         - Build pageable and specification, then query repository.
     *         - Map entities to response DTO and return pagination data.
     *
     * 4.Remark:
     *         Null request is treated as empty request.
     *
     * </PRE>
     * @param request project search request
     * @return project search data including items and pagination
     * @exception BusinessException when request is invalid
     */
    @Override
    public ProjectSearchData searchProjects(ProjectSearchRequest request) {
        ProjectSearchRequest requestValue = request == null ? new ProjectSearchRequest(null, null, null, null) : request;
        validateDateRange(requestValue);

        int page = getPage(requestValue);
        int pageSize = getPageSize(requestValue);
        Sort sort = buildSort(requestValue);
        Pageable pageable = PageRequest.of(page - 1, pageSize, sort);

        UUID currentUserId = securityUtil.getCurrentUserIdFromToken();
        UserRole currentUserRole = securityUtil.getCurrentUserRoleFromToken();

        Specification<Project> specification = buildSpecification(requestValue, currentUserId, currentUserRole);
        Page<Project> projectPage = projectRepository.findAll(specification, pageable);

        List<ProjectSearchData.Item> items = projectPage.getContent()
                .stream()
                .map(this::mapItem)
                .toList();

        ResponsePagination pagination = new ResponsePagination(
                page,
                pageSize,
                projectPage.getTotalElements(),
                projectPage.getTotalPages(),
                projectPage.hasNext()
        );

        return new ProjectSearchData(items, pagination);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    validateDateRange
     *
     * 2.The outline:
     *         Validate created date range in filter section.
     *
     * 3.Function explanation:
     *         - Skip validation when filter is empty.
     *         - Read createdFrom and createdTo values.
     *         - Throw business exception if createdFrom is after createdTo.
     *
     * 4.Remark:
     *         Validate only when both values are provided.
     *
     * </PRE>
     * @param request normalized project search request
     * @exception BusinessException when date range is invalid
     */
    private void validateDateRange(ProjectSearchRequest request) {
        if (request.filter() == null) {
            return;
        }

        OffsetDateTime createdFrom = request.filter().createdFrom();
        OffsetDateTime createdTo = request.filter().createdTo();

        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new BusinessException(ProjectErrorCode.PROJECT_INVALID_DATE_RANGE);
        }
    }

    /**
     * <PRE>
     * 1.Function name:
     *    getPage
     *
     * 2.The outline:
     *         Resolve page number from request with default value.
     *
     * 3.Function explanation:
     *         - Return default page when pagination or page is missing.
     *         - Validate page value must be greater than zero.
     *         - Return requested page value.
     *
     * 4.Remark:
     *         Page index for request is 1-based.
     *
     * </PRE>
     * @param request normalized project search request
     * @return page number
     * @exception BusinessException when page is invalid
     */
    private int getPage(ProjectSearchRequest request) {
        if (request.pagination() == null || request.pagination().page() == null) {
            return DEFAULT_PAGE;
        }

        if (request.pagination().page() < 1) {
            throw new BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
        }

        return request.pagination().page();
    }

    /**
     * <PRE>
     * 1.Function name:
     *    getPageSize
     *
     * 2.The outline:
     *         Resolve page size from request with default value.
     *
     * 3.Function explanation:
     *         - Return default page size when value is missing.
     *         - Validate page size must be greater than zero.
     *         - Return requested page size value.
     *
     * 4.Remark:
     *         Default page size is applied for empty request.
     *
     * </PRE>
     * @param request normalized project search request
     * @return page size
     * @exception BusinessException when page size is invalid
     */
    private int getPageSize(ProjectSearchRequest request) {
        if (request.pagination() == null || request.pagination().pageSize() == null) {
            return DEFAULT_PAGE_SIZE;
        }

        if (request.pagination().pageSize() < 1) {
            throw new BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
        }

        return request.pagination().pageSize();
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildSort
     *
     * 2.The outline:
     *         Build sort configuration from request sort section.
     *
     * 3.Function explanation:
     *         - Return default sort when sort section is empty.
     *         - Validate sortBy against allowed fields.
     *         - Validate and convert sortOrder to Spring direction.
     *         - Return sort object for pageable query.
     *
     * 4.Remark:
     *         Default sort is createdAt DESC.
     *
     * </PRE>
     * @param request normalized project search request
     * @return sort configuration
     * @exception BusinessException when sort input is invalid
     */
    private Sort buildSort(ProjectSearchRequest request) {
        if (request.sort() == null || !StringUtils.hasText(request.sort().sortBy())) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }

        String sortBy = request.sort().sortBy();
        if (!ALLOWED_SORT_BY.contains(sortBy)) {
            throw new BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
        }

        Sort.Direction direction = Sort.Direction.DESC;
        if (StringUtils.hasText(request.sort().sortOrder())) {
            String sortOrder = request.sort().sortOrder().trim().toUpperCase(Locale.ROOT);
            if (!"ASC".equals(sortOrder) && !"DESC".equals(sortOrder)) {
                throw new BusinessException(ProjectErrorCode.PROJECT_INVALID_INPUT);
            }
            direction = Sort.Direction.fromString(sortOrder);
        }

        return Sort.by(direction, sortBy);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildSpecification
     *
     * 2.The outline:
     *         Build JPA specification from optional search conditions.
     *
     * 3.Function explanation:
     *         - Start from base condition to exclude deleted projects.
     *         - Add keyword condition for name or description when provided.
     *         - Add status and created date filters when present.
     *         - Return final combined predicate.
     *
     * 4.Remark:
     *         Conditions are added only when request has values.
     *
     * </PRE>
     * @param request normalized project search request
      * @param currentUserId authenticated user id from token
      * @param currentUserRole authenticated user role from token
      * @return project query specification
     */
    private Specification<Project> buildSpecification(ProjectSearchRequest request, UUID currentUserId, UserRole currentUserRole) {
        return (root, query, cb) -> {
            Specification<Project> specification = Specification.where((projectRoot, q, criteriaBuilder) -> criteriaBuilder.isNull(projectRoot.get("deletedAt")));

            if (currentUserRole != UserRole.ADMIN) {
                specification = specification.and((projectRoot, q, criteriaBuilder) -> {
                    var membershipSubQuery = q.subquery(UUID.class);
                    var memberRoot = membershipSubQuery.from(ProjectMember.class);
                    membershipSubQuery.select(memberRoot.get("id"));
                    membershipSubQuery.where(
                            criteriaBuilder.equal(memberRoot.get("project").get("id"), projectRoot.get("id")),
                            criteriaBuilder.equal(memberRoot.get("user").get("id"), currentUserId),
                            criteriaBuilder.equal(memberRoot.get("role"), ProjectMemberRole.PROJECT_MANAGER),
                            criteriaBuilder.isNull(memberRoot.get("deletedAt"))
                    );
                    return criteriaBuilder.exists(membershipSubQuery);
                });
            }

            if (StringUtils.hasText(request.keywords())) {
                String keyword = "%" + request.keywords().trim().toLowerCase(Locale.ROOT) + "%";
                specification = specification.and((projectRoot, q, criteriaBuilder) -> criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(projectRoot.get("name")), keyword),
                        criteriaBuilder.like(criteriaBuilder.lower(projectRoot.get("description")), keyword)
                ));
            }

            if (request.filter() != null && request.filter().status() != null) {
                specification = specification.and((projectRoot, q, criteriaBuilder) -> criteriaBuilder.equal(projectRoot.get("status"), request.filter().status()));
            }

            if (request.filter() != null && request.filter().createdFrom() != null) {
                specification = specification.and((projectRoot, q, criteriaBuilder) -> criteriaBuilder.greaterThanOrEqualTo(projectRoot.get("createdAt"), request.filter().createdFrom()));
            }

            if (request.filter() != null && request.filter().createdTo() != null) {
                specification = specification.and((projectRoot, q, criteriaBuilder) -> criteriaBuilder.lessThanOrEqualTo(projectRoot.get("createdAt"), request.filter().createdTo()));
            }

            return specification.toPredicate(root, query, cb);
        };
    }

    /**
     * <PRE>
     * 1.Function name:
     *    mapItem
     *
     * 2.The outline:
     *         Convert project entity to project search response item.
     *
     * 3.Function explanation:
     *         - Read creator information from project entity.
     *         - Create CreatedBy DTO from creator fields.
     *         - Build and return Item DTO.
     *
     * 4.Remark:
     *         Creator fields are mapped safely when value is null.
     *
     * </PRE>
     * @param project project entity
     * @return mapped response item
     */
    private ProjectSearchData.Item mapItem(Project project) {
        User createdBy = project.getCreatedBy();
        UserSummary createdByDto = new UserSummary(
                createdBy != null ? createdBy.getId() : null,
                createdBy != null ? createdBy.getFullName() : null
        );

        return new ProjectSearchData.Item(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                createdByDto
        );
    }

    /**
     * <PRE>
     * 1.Function name:
     *    mapDetail
     *
     * 2.The outline:
     *         Convert project entity to project detail response data.
     *
     * 3.Function explanation:
     *         - Read creator information from project entity.
     *         - Build createdBy DTO safely when creator is null.
     *         - Build and return project detail DTO.
     *
     * 4.Remark:
     *         Mapping keeps API independent from JPA entity shape.
     *
     * </PRE>
     * @param project project entity
     * @return mapped project detail data
     */
    private ProjectDetailData mapDetail(Project project) {
        User createdBy = project.getCreatedBy();
        UserSummary createdByDto = new UserSummary(
                createdBy != null ? createdBy.getId() : null,
                createdBy != null ? createdBy.getFullName() : null
        );

        List<ProjectDetailData.Member> members = projectMemberRepository
                .findAllByProject_IdAndDeletedAtIsNull(project.getId())
                .stream()
                .map(member -> new ProjectDetailData.Member(
                        member.getUser() != null ? member.getUser().getId() : null,
                        member.getUser() != null ? member.getUser().getFullName() : null,
                        member.getRole()
                ))
                .toList();

        return new ProjectDetailData(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                createdByDto,
                project.getCreatedAt(),
                members
        );
    }
}

