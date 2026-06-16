package sdc.taskmanagement.service.impl;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.common.utils.PaginationHelper;
import sdc.taskmanagement.common.utils.SortHelper;
import sdc.taskmanagement.dto.template.EmailTemplateSearchData;
import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;
import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.enums.EmailErrorCode;
import sdc.taskmanagement.model.EmailTemplateMapper;
import sdc.taskmanagement.model.EmailTemplateSpecificationBuilder;
import sdc.taskmanagement.model.EmailTemplateValidator;
import sdc.taskmanagement.repository.EmailTemplateRepository;
import sdc.taskmanagement.service.EmailTemplateQueryService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;

/**
 * Implementation of email template read operations.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
public class EmailTemplateQueryServiceImpl implements EmailTemplateQueryService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final Set<String> ALLOWED_SORT_BY = Set.of("emailType", "version", "subject", "isActive", "createdAt", "updatedAt");

    private final EmailTemplateRepository emailTemplateRepository;
    private final EmailTemplateMapper emailTemplateMapper;
    private final EmailTemplateSpecificationBuilder specificationBuilder;
    private final EmailTemplateValidator emailTemplateValidator;

    /**
     * <PRE>
     * 1.Function name:
     *    searchEmailTemplates
     *
     * 2.The outline:
     *         Search email templates with pageable specification support.
     *
     * 3.Function explanation:
     *         Normalize the incoming request, validate it, resolve paging and sort, then map the page result.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request search request
     * @return search result payload
     */
    @Override
    public EmailTemplateSearchData searchEmailTemplates(EmailTemplateSearchRequest request) {
        EmailTemplateSearchRequest resolvedRequest = request == null
                ? new EmailTemplateSearchRequest(null, null, null, null)
                : request;

        emailTemplateValidator.validateSearchRequest(resolvedRequest);

        int page = PaginationHelper.resolvePage(resolvedRequest.pagination(), DEFAULT_PAGE, EmailErrorCode.EMAIL_INVALID_INPUT);
        int pageSize = PaginationHelper.resolvePageSize(resolvedRequest.pagination(), DEFAULT_PAGE_SIZE, EmailErrorCode.EMAIL_INVALID_INPUT);
        Sort sort = buildSort(resolvedRequest);
        Pageable pageable = PageRequest.of(page - 1, pageSize, sort);

        Specification<EmailTemplate> specification = specificationBuilder.buildSpecification(resolvedRequest);
        Page<EmailTemplate> templatePage = emailTemplateRepository.findAll(specification, pageable);

        List<EmailTemplateSearchData.Item> items = templatePage.getContent().stream()
                .map(emailTemplateMapper::mapSearchItem)
                .toList();

        ResponsePagination pagination = PaginationHelper.buildResponsePagination(page, pageSize, templatePage);
        return new EmailTemplateSearchData(items, pagination);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildSort
     *
     * 2.The outline:
     *         Build a validated sort definition for email template search.
     *
     * 3.Function explanation:
     *         Accept only the supported sort fields and map logical version sort to the embedded id path.
     *
     * 4.Remark:
     *         Default sort is createdAt descending.
     *
     * </PRE>
     * @param request search request
     * @return resolved spring sort
     * @exception BusinessException when sort field is invalid
     */
    private Sort buildSort(EmailTemplateSearchRequest request) {
        if (request.sort() == null || !StringUtils.hasText(request.sort().sortBy())) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }

        String sortBy = request.sort().sortBy().trim();
        if (!ALLOWED_SORT_BY.contains(sortBy)) {
            throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        String sortProperty = "version".equals(sortBy) ? "id.version" : sortBy;
        Sort.Direction direction = SortHelper.resolveDirection(request.sort().sortOrder(), Sort.Direction.DESC, EmailErrorCode.EMAIL_INVALID_INPUT);
        return Sort.by(direction, sortProperty);
    }
}