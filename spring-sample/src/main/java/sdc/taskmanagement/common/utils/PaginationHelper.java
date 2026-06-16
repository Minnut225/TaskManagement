package sdc.taskmanagement.common.utils;

import org.springframework.data.domain.Page;

import sdc.taskmanagement.common.exception.BaseErrorCode;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;

/**
 * Shared helper for request/response pagination processing.
 * @version 1.0
 * @author Thanh
 */
public final class PaginationHelper {

    private PaginationHelper() {
    }

    /**
     * <PRE>
     * 1.Function name:
     *    resolvePage
     *
     * 2.The outline:
     *         Resolve page value from request pagination.
     *
     * 3.Function explanation:
     *         Return default value when page is missing and validate positive number when provided.
     *
     * 4.Remark:
     *         Request page is treated as 1-based.
     *
     * </PRE>
     * @param pagination request pagination block
     * @param defaultPage default page value
     * @param invalidInputCode error code for invalid page
     * @return resolved page number
     * @exception BusinessException when page is less than 1
     */
    public static int resolvePage(RequestPagination pagination, int defaultPage, BaseErrorCode invalidInputCode) {
        Integer page = pagination != null ? pagination.page() : null;
        return resolvePositiveOrDefault(page, defaultPage, invalidInputCode);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    resolvePageSize
     *
     * 2.The outline:
     *         Resolve page size value from request pagination.
     *
     * 3.Function explanation:
     *         Return default value when pageSize is missing and validate positive number when provided.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param pagination request pagination block
     * @param defaultPageSize default page size value
     * @param invalidInputCode error code for invalid page size
     * @return resolved page size
     * @exception BusinessException when page size is less than 1
     */
    public static int resolvePageSize(RequestPagination pagination, int defaultPageSize, BaseErrorCode invalidInputCode) {
        Integer pageSize = pagination != null ? pagination.pageSize() : null;
        return resolvePositiveOrDefault(pageSize, defaultPageSize, invalidInputCode);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildResponsePagination
     *
     * 2.The outline:
     *         Build API pagination DTO from page result.
     *
     * 3.Function explanation:
     *         Map resolved page info and page metadata to standardized response payload.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param page resolved page number
     * @param pageSize resolved page size
     * @param pageData spring page result
     * @return response pagination DTO
     */
    public static ResponsePagination buildResponsePagination(int page, int pageSize, Page<?> pageData) {
        return new ResponsePagination(
                page,
                pageSize,
                pageData.getTotalElements(),
                pageData.getTotalPages(),
                pageData.hasNext()
        );
    }

    /**
     * <PRE>
     * 1.Function name:
     *    resolvePositiveOrDefault
     *
     * 2.The outline:
     *         Resolve positive integer with default fallback.
     *
     * 3.Function explanation:
     *         Return default when value is null and throw business exception when value is below 1.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param value input integer value
     * @param defaultValue fallback value
     * @param invalidInputCode error code for invalid value
     * @return resolved positive value
     * @exception BusinessException when value is less than 1
     */
    public static int resolvePositiveOrDefault(Integer value, int defaultValue, BaseErrorCode invalidInputCode) {
        if (value == null) {
            return defaultValue;
        }
        if (value < 1) {
            throw new BusinessException(invalidInputCode);
        }
        return value;
    }
}

