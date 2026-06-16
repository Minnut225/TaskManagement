package sdc.taskmanagement.common.validation;

import java.time.OffsetDateTime;

import sdc.taskmanagement.common.exception.BaseErrorCode;
import sdc.taskmanagement.common.exception.BusinessException;

/**
 * Shared validator for date-time range request checks across service modules.
 * @version 1.0
 * @author Thanh
 */
public final class DateTimeRangeValidator {

    private DateTimeRangeValidator() {
    }

    /**
     * <PRE>
     * 1.Function name:
     *    validateRange
     *
     * 2.The outline:
     *         Validate date-time range boundaries.
     *
     * 3.Function explanation:
     *         - Skip validation when one boundary is missing.
     *         - Compare from and to when both are provided.
     *         - Throw BusinessException with provided error code when from is after to.
     *
     * 4.Remark:
     *         Equal boundaries are valid.
     *
     * </PRE>
     * @param from start date-time boundary
     * @param to end date-time boundary
     * @param errorCode domain error code used for invalid range
     * @exception BusinessException when from is after to
     */
    public static void validateRange(OffsetDateTime from, OffsetDateTime to, BaseErrorCode errorCode) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException(errorCode);
        }
    }
}

