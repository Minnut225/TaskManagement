package sdc.taskmanagement.common.utils;

import org.springframework.data.domain.Sort;
import org.springframework.util.StringUtils;

import sdc.taskmanagement.common.exception.BaseErrorCode;
import sdc.taskmanagement.common.exception.BusinessException;

import java.util.Locale;

/**
 * Shared helper for resolving sort direction from request payloads.
 * @version 1.0
 * @author Thanh
 */
public final class SortHelper {

    private SortHelper() {
    }

    /**
     * <PRE>
     * 1.Function name:
     *    resolveDirection
     *
     * 2.The outline:
     *         Resolve sort direction from sortOrder text.
     *
     * 3.Function explanation:
     *         Use default direction for empty value, normalize provided value, and validate allowed direction values.
     *
     * 4.Remark:
     *         Only ASC and DESC are accepted.
     *
     * </PRE>
     * @param sortOrder sort order text from request
     * @param defaultDirection default direction when sortOrder is empty
     * @param invalidInputCode error code for invalid sortOrder
     * @return resolved spring sort direction
     * @exception BusinessException when sortOrder is invalid
     */
    public static Sort.Direction resolveDirection(String sortOrder, Sort.Direction defaultDirection, BaseErrorCode invalidInputCode) {
        if (!StringUtils.hasText(sortOrder)) {
            return defaultDirection;
        }

        String normalizedSortOrder = sortOrder.trim().toUpperCase(Locale.ROOT);
        if (!"ASC".equals(normalizedSortOrder) && !"DESC".equals(normalizedSortOrder)) {
            throw new BusinessException(invalidInputCode);
        }

        return Sort.Direction.fromString(normalizedSortOrder);
    }
}

