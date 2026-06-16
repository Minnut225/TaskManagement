package sdc.taskmanagement.model;

import org.springframework.stereotype.Component;

import sdc.taskmanagement.common.validation.DateTimeRangeValidator;
import sdc.taskmanagement.dto.project.ProjectSearchRequest;
import sdc.taskmanagement.enums.ProjectErrorCode;

/**
 * Validator for project request payloads and related filter rules.
 * @version 1.0
 * @author Thanh
 */
@Component
public class ProjectValidator {

    /**
     * Validate project search request payload.
     * @param request search request
     */
    public void validateSearchRequest(ProjectSearchRequest request) {
        if (request == null || request.filter() == null) {
            return;
        }

        DateTimeRangeValidator.validateRange(
                request.filter().createdFrom(),
                request.filter().createdTo(),
                ProjectErrorCode.PROJECT_INVALID_DATE_RANGE
        );
    }
}
