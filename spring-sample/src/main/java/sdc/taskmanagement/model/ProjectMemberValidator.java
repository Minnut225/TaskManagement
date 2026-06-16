package sdc.taskmanagement.model;

import org.springframework.stereotype.Component;

import sdc.taskmanagement.common.validation.DateTimeRangeValidator;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.enums.ProjectErrorCode;

/**
 * Validator for project member request payloads.
 * @version 1.0
 * @author Thanh
 */
@Component
public class ProjectMemberValidator {

    public void validateSearchRequest(SearchMembersRequest request) {
        if (request == null || request.filter() == null) {
            return;
        }

        DateTimeRangeValidator.validateRange(
                request.filter().joinedFrom(),
                request.filter().joinedTo(),
                ProjectErrorCode.PROJECT_INVALID_DATE_RANGE
        );
    }
}
