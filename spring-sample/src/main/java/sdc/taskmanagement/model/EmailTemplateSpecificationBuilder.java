package sdc.taskmanagement.model;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;
import sdc.taskmanagement.entity.EmailTemplate;

import java.util.Locale;

/**
 * Builds JPA specifications for email template search queries.
 * @version 1.0
 * @author Thanh
 */
@Component
public class EmailTemplateSpecificationBuilder {

    /**
     * <PRE>
     * 1.Function name:
     *    buildSpecification
     *
     * 2.The outline:
     *         Build email template query specification for search.
     *
     * 3.Function explanation:
     *         Add optional keyword, filter, and date predicates only when the request provides them.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request search request
     * @return specification for email template search
     */
    public Specification<EmailTemplate> buildSpecification(EmailTemplateSearchRequest request) {
          return buildSpecificationInternal(request);
    }

      /**
       * <PRE>
       * 1.Function name:
       *    buildSpecificationInternal
       *
       * 2.The outline:
       *         Build the email template specification by composing optional predicates.
       *
       * 3.Function explanation:
       *         Initialize a neutral specification and apply each search filter in sequence.
       *
       * 4.Remark:
       *         None
       *
       * </PRE>
       * @param request search request
       * @return specification for email template search
       */
      private Specification<EmailTemplate> buildSpecificationInternal(EmailTemplateSearchRequest request) {
          Specification<EmailTemplate> specification = Specification.where(
                  (templateRoot, query, criteriaBuilder) -> criteriaBuilder.conjunction()
          );

          EmailTemplateSearchRequest.Filter filter = request == null ? null : request.filter();

          specification = applyKeywordSpecification(specification, request);
          specification = applyEmailTypeSpecification(specification, filter);
          specification = applyIsActiveSpecification(specification, filter);
          specification = applyVersionSpecification(specification, filter);
          specification = applyCreatedFromSpecification(specification, filter);
          specification = applyCreatedToSpecification(specification, filter);
          specification = applyUpdatedFromSpecification(specification, filter);
          specification = applyUpdatedToSpecification(specification, filter);

          return specification;
      }

    /**
     * <PRE>
     * 1.Function name:
     *    applyKeywordSpecification
     *
     * 2.The outline:
     *         Add the keyword predicate when the request contains searchable text.
     *
     * 3.Function explanation:
     *         Normalize the keyword once and match it against subject and content fields.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param specification current specification chain
     * @param request search request
     * @return updated specification chain
     */
    private Specification<EmailTemplate> applyKeywordSpecification(Specification<EmailTemplate> specification,
                                                                    EmailTemplateSearchRequest request) {
        if (request == null || !StringUtils.hasText(request.keywords())) {
            return specification;
        }

        String keyword = "%" + request.keywords().trim().toLowerCase(Locale.ROOT) + "%";
        return specification.and((templateRoot, query, criteriaBuilder) -> criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(templateRoot.get("subject")), keyword),
                criteriaBuilder.like(criteriaBuilder.lower(templateRoot.get("content")), keyword)
        ));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    applyEmailTypeSpecification
     *
     * 2.The outline:
     *         Add the email type predicate when a filter value is provided.
     *
     * 3.Function explanation:
     *         Compare the requested email type with the template email type.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param specification current specification chain
     * @param filter search filter
     * @return updated specification chain
     */
    private Specification<EmailTemplate> applyEmailTypeSpecification(Specification<EmailTemplate> specification,
                                                                      EmailTemplateSearchRequest.Filter filter) {
        if (filter == null || filter.emailType() == null) {
            return specification;
        }

        return specification.and((templateRoot, query, criteriaBuilder) ->
                criteriaBuilder.equal(templateRoot.get("emailType"), filter.emailType()));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    applyIsActiveSpecification
     *
     * 2.The outline:
     *         Add the active-state predicate when a filter value is provided.
     *
     * 3.Function explanation:
     *         Compare the requested active flag with the template active flag.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param specification current specification chain
     * @param filter search filter
     * @return updated specification chain
     */
    private Specification<EmailTemplate> applyIsActiveSpecification(Specification<EmailTemplate> specification,
                                                                     EmailTemplateSearchRequest.Filter filter) {
        if (filter == null || filter.isActive() == null) {
            return specification;
        }

        return specification.and((templateRoot, query, criteriaBuilder) ->
                criteriaBuilder.equal(templateRoot.get("isActive"), filter.isActive()));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    applyVersionSpecification
     *
     * 2.The outline:
     *         Add the version predicate when a filter value is provided.
     *
     * 3.Function explanation:
     *         Compare the requested version with the embedded template version.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param specification current specification chain
     * @param filter search filter
     * @return updated specification chain
     */
    private Specification<EmailTemplate> applyVersionSpecification(Specification<EmailTemplate> specification,
                                                                    EmailTemplateSearchRequest.Filter filter) {
        if (filter == null || filter.version() == null) {
            return specification;
        }

        return specification.and((templateRoot, query, criteriaBuilder) ->
                criteriaBuilder.equal(templateRoot.get("id").get("version"), filter.version()));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    applyCreatedFromSpecification
     *
     * 2.The outline:
     *         Add the created-from predicate when a filter value is provided.
     *
     * 3.Function explanation:
     *         Keep templates created on or after the requested timestamp.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param specification current specification chain
     * @param filter search filter
     * @return updated specification chain
     */
    private Specification<EmailTemplate> applyCreatedFromSpecification(Specification<EmailTemplate> specification,
                                                                       EmailTemplateSearchRequest.Filter filter) {
        if (filter == null || filter.createdFrom() == null) {
            return specification;
        }

        return specification.and((templateRoot, query, criteriaBuilder) ->
                criteriaBuilder.greaterThanOrEqualTo(templateRoot.get("createdAt"), filter.createdFrom()));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    applyCreatedToSpecification
     *
     * 2.The outline:
     *         Add the created-to predicate when a filter value is provided.
     *
     * 3.Function explanation:
     *         Keep templates created on or before the requested timestamp.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param specification current specification chain
     * @param filter search filter
     * @return updated specification chain
     */
    private Specification<EmailTemplate> applyCreatedToSpecification(Specification<EmailTemplate> specification,
                                                                     EmailTemplateSearchRequest.Filter filter) {
        if (filter == null || filter.createdTo() == null) {
            return specification;
        }

        return specification.and((templateRoot, query, criteriaBuilder) ->
                criteriaBuilder.lessThanOrEqualTo(templateRoot.get("createdAt"), filter.createdTo()));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    applyUpdatedFromSpecification
     *
     * 2.The outline:
     *         Add the updated-from predicate when a filter value is provided.
     *
     * 3.Function explanation:
     *         Keep templates updated on or after the requested timestamp.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param specification current specification chain
     * @param filter search filter
     * @return updated specification chain
     */
    private Specification<EmailTemplate> applyUpdatedFromSpecification(Specification<EmailTemplate> specification,
                                                                       EmailTemplateSearchRequest.Filter filter) {
        if (filter == null || filter.updatedFrom() == null) {
            return specification;
        }

        return specification.and((templateRoot, query, criteriaBuilder) ->
                criteriaBuilder.greaterThanOrEqualTo(templateRoot.get("updatedAt"), filter.updatedFrom()));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    applyUpdatedToSpecification
     *
     * 2.The outline:
     *         Add the updated-to predicate when a filter value is provided.
     *
     * 3.Function explanation:
     *         Keep templates updated on or before the requested timestamp.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param specification current specification chain
     * @param filter search filter
     * @return updated specification chain
     */
    private Specification<EmailTemplate> applyUpdatedToSpecification(Specification<EmailTemplate> specification,
                                                                     EmailTemplateSearchRequest.Filter filter) {
        if (filter == null || filter.updatedTo() == null) {
            return specification;
        }

        return specification.and((templateRoot, query, criteriaBuilder) ->
                criteriaBuilder.lessThanOrEqualTo(templateRoot.get("updatedAt"), filter.updatedTo()));
    }
}