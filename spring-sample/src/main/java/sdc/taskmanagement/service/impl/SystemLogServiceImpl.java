package sdc.taskmanagement.service.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.common.utils.PaginationHelper;
import sdc.taskmanagement.common.utils.SortHelper;
import sdc.taskmanagement.common.validation.DateTimeRangeValidator;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsData;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsRequest;
import sdc.taskmanagement.dto.systemlog.SystemLogData;
import sdc.taskmanagement.entity.SystemLog;
import sdc.taskmanagement.enums.SystemLogErrorCode;
import sdc.taskmanagement.repository.SystemLogRepository;
import sdc.taskmanagement.service.SystemLogService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.*;

/**
 * Skeleton implementation for system log service operations.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class SystemLogServiceImpl implements SystemLogService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final String ENTITY_TYPE = "entityType";
    private static final String CREATE_AT = "createdAt";
    private static final Set<String> ALLOWED_SORT_BY = Set.of("actionType", ENTITY_TYPE, CREATE_AT);

    private final SystemLogRepository systemLogRepository;
    private final ObjectMapper objectMapper;

    /**
     * <PRE>
     * 1.Function name:
     *    getSystemLogs
     *
     * 2.The outline:
     *         Skeleton handler for searching system logs.
     *
     * 3.Function explanation:
     *         Apply filters and map data in future implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request search request
     * @return system log search payload
     */
    @Override
    public SearchSystemLogsData getSystemLogs(SearchSystemLogsRequest request) {
        SearchSystemLogsRequest requestValue = request == null ? new SearchSystemLogsRequest(null, null, null, null) : request;
        validateDateRange(requestValue);

        int page = PaginationHelper.resolvePage(requestValue.pagination(), DEFAULT_PAGE, SystemLogErrorCode.SYSTEM_LOG_INVALID_INPUT);
        int pageSize = PaginationHelper.resolvePageSize(requestValue.pagination(), DEFAULT_PAGE_SIZE, SystemLogErrorCode.SYSTEM_LOG_INVALID_INPUT);
        Sort sort = buildSort(requestValue);
        Pageable pageable = PageRequest.of(page - 1, pageSize, sort);

        Specification<SystemLog> specification = buildSpecification(requestValue);
        Page<SystemLog> systemLogPage = systemLogRepository.findAll(specification, pageable);

        List<SystemLogData> items = systemLogPage.getContent().stream().map(this::mapSystemLogData).toList();
        ResponsePagination pagination = PaginationHelper.buildResponsePagination(page, pageSize, systemLogPage);

        return new SearchSystemLogsData(items, pagination);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    validateDateRange
     *
     * 2.The outline:
     *         Validate created date range in system log filter.
     *
     * 3.Function explanation:
     *         - Skip when filter section is absent.
     *         - Compare createdFrom and createdTo when both exist.
     *         - Throw business exception when from is after to.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request normalized system log search request
     * @exception BusinessException when date range is invalid
     */
    private void validateDateRange(SearchSystemLogsRequest request) {
        if (request.filter() == null) {
            return;
        }

        DateTimeRangeValidator.validateRange(
                request.filter().createdFrom(),
                request.filter().createdTo(),
                SystemLogErrorCode.SYSTEM_LOG_INVALID_DATE_RANGE
        );
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildSort
     *
     * 2.The outline:
     *         Resolve sorting settings for system log search.
     *
     * 3.Function explanation:
     *         - Use default createdAt DESC when sort section is empty.
     *         - Validate sortBy against allowed fields.
     *         - Resolve sort direction by shared helper.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request normalized system log search request
     * @return spring sort object
     * @exception BusinessException when sort input is invalid
     */
    private Sort buildSort(SearchSystemLogsRequest request) {
        if (request.sort() == null || !StringUtils.hasText(request.sort().sortBy())) {
            return Sort.by(Sort.Direction.DESC, CREATE_AT);
        }

        String sortBy = request.sort().sortBy();
        if (!ALLOWED_SORT_BY.contains(sortBy)) {
            throw new BusinessException(SystemLogErrorCode.SYSTEM_LOG_INVALID_INPUT);
        }

        Sort.Direction direction = SortHelper.resolveDirection(
                request.sort().sortOrder(),
                Sort.Direction.DESC,
                SystemLogErrorCode.SYSTEM_LOG_INVALID_INPUT
        );

        return Sort.by(direction, sortBy);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildSpecification
     *
     * 2.The outline:
     *         Build JPA specification from request filters.
     *
     * 3.Function explanation:
     *         - Add keyword search across action/entity/description fields.
     *         - Add entity type filter when provided.
     *         - Add created date range filter by shared utility.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request normalized system log search request
     * @return system log specification
     */
    private Specification<SystemLog> buildSpecification(SearchSystemLogsRequest request) {
        return (root, query, cb) -> {
            Specification<SystemLog> specification = Specification.where(null);

            if (StringUtils.hasText(request.keywords())) {
                String keyword = "%" + request.keywords().trim().toLowerCase(Locale.ROOT) + "%";
                specification = specification.and((systemLogRoot, q, builder) -> builder.or(
                        builder.like(builder.lower(systemLogRoot.get("actionType")), keyword),
                        builder.like(builder.lower(systemLogRoot.get(ENTITY_TYPE)), keyword),
                        builder.like(builder.lower(systemLogRoot.get("description")), keyword)
                ));
            }

            if (request.filter() != null && request.filter().entityType() != null) {
                specification = specification.and((systemLogRoot, q, builder) ->
                        builder.equal(systemLogRoot.get(ENTITY_TYPE), request.filter().entityType().name()));
            }

            if (request.filter() != null) {
                specification = addCreatedAtFilter(specification, request.filter().createdFrom(), request.filter().createdTo());
            }

            return specification.toPredicate(root, query, cb);
        };
    }

    /**
     * <PRE>
     * 1.Function name:
     *    addCreatedAtFilter
     *
     * 2.The outline:
     *         Append createdAt date-time range conditions to a specification.
     *
     * 3.Function explanation:
     *         Add from and to predicates only when the corresponding boundary values exist.
     *
     * 4.Remark:
     *         Reused to keep createdAt range predicate logic in one place.
     *
     * </PRE>
     * @param specification current specification
     * @param from lower boundary
     * @param to upper boundary
     * @return updated specification
     */
    private Specification<SystemLog> addCreatedAtFilter(
            Specification<SystemLog> specification,
            OffsetDateTime from,
            OffsetDateTime to
    ) {
        if (from != null) {
            specification = specification.and((root, q, builder) -> builder.greaterThanOrEqualTo(root.get(CREATE_AT), from));
        }
        if (to != null) {
            specification = specification.and((root, q, builder) -> builder.lessThanOrEqualTo(root.get(CREATE_AT), to));
        }
        return specification;
    }

    /**
     * <PRE>
     * 1.Function name:
     *    mapSystemLogData
     *
     * 2.The outline:
     *         Map system log entity to API response item.
     *
     * 3.Function explanation:
     *         - Read actor id safely when actor exists.
     *         - Parse old/new JSON payload to map data.
     *         - Build response DTO detached from JPA entity.
     *
     * 4.Remark:
     *         Invalid JSON payload is returned as null map for backward compatibility.
     *
     * </PRE>
     * @param systemLog system log entity
     * @return mapped response item
     */
    private SystemLogData mapSystemLogData(SystemLog systemLog) {
        return new SystemLogData(
                systemLog.getId(),
                systemLog.getActor() != null ? systemLog.getActor().getId() : null,
                systemLog.getActionType(),
                systemLog.getEntityType(),
                systemLog.getEntityId(),
                parseJsonMap(systemLog.getOldData()),
                parseJsonMap(systemLog.getNewData()),
                systemLog.getDescription(),
                systemLog.getCreatedAt()
        );
    }

    /**
     * <PRE>
     * 1.Function name:
     *    parseJsonMap
     *
     * 2.The outline:
     *         Parse JSON text to a map structure for API output.
     *
     * 3.Function explanation:
     *         - Return null for empty input.
     *         - Parse using ObjectMapper when JSON exists.
     *         - Return null if JSON cannot be parsed.
     *
     * 4.Remark:
     *         Parsing failure does not break search API response.
     *
     * </PRE>
     * @param json json text from database
     * @return parsed map or null
     */
    private Map<String, Object> parseJsonMap(String json) {
        if (!StringUtils.hasText(json)) {
            return Collections.emptyMap();
        }

        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (IOException ex) {
            return Collections.emptyMap();
        }
    }
}


