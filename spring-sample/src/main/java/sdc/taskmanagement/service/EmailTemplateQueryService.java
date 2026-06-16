package sdc.taskmanagement.service;

import sdc.taskmanagement.dto.template.EmailTemplateSearchData;
import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;

/**
 * Service contract for email template read operations.
 * @version 1.0
 * @author Thanh
 */
public interface EmailTemplateQueryService {

    /**
     * <PRE>
     * 1.Function name:
     *    searchEmailTemplates
     *
     * 2.The outline:
     *         Search email templates with keyword, filters, pagination, and sorting.
     *
     * 3.Function explanation:
     *         Validate the request, resolve pagination, build specification, and return paged results.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request search request
     * @return search result payload
     */
    EmailTemplateSearchData searchEmailTemplates(EmailTemplateSearchRequest request);
}