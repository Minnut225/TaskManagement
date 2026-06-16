package sdc.taskmanagement.model;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import sdc.taskmanagement.dto.project.ProjectSearchRequest;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.enums.UserRole;

import java.util.Locale;
import java.util.UUID;

/**
 * Builds JPA specifications for project search queries.
 * @version 1.0
 * @author Thanh
 */
@Component
public class ProjectSpecificationBuilder {

    /**
     * Build project query specification for search.
     * @param request search request
     * @param currentUserId authenticated user id
     * @param currentUserRole authenticated user role
     * @return specification for project search
     */
    public Specification<Project> buildSpecification(ProjectSearchRequest request,
                                                     UUID currentUserId,
                                                     UserRole currentUserRole) {
        return (root, query, cb) -> {
            Specification<Project> specification = Specification.where(
                    (projectRoot, q, criteriaBuilder) -> criteriaBuilder.isNull(projectRoot.get("deletedAt"))
            );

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

            if (request != null && StringUtils.hasText(request.keywords())) {
                String keyword = "%" + request.keywords().trim().toLowerCase(Locale.ROOT) + "%";
                specification = specification.and((projectRoot, q, criteriaBuilder) -> criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(projectRoot.get("name")), keyword),
                        criteriaBuilder.like(criteriaBuilder.lower(projectRoot.get("description")), keyword)
                ));
            }

            if (request != null && request.filter() != null && request.filter().status() != null) {
                specification = specification.and((projectRoot, q, criteriaBuilder) -> criteriaBuilder.equal(projectRoot.get("status"), request.filter().status()));
            }

            if (request != null && request.filter() != null && request.filter().createdFrom() != null) {
                specification = specification.and((projectRoot, q, criteriaBuilder) -> criteriaBuilder.greaterThanOrEqualTo(projectRoot.get("createdAt"), request.filter().createdFrom()));
            }

            if (request != null && request.filter() != null && request.filter().createdTo() != null) {
                specification = specification.and((projectRoot, q, criteriaBuilder) -> criteriaBuilder.lessThanOrEqualTo(projectRoot.get("createdAt"), request.filter().createdTo()));
            }

            return specification.toPredicate(root, query, cb);
        };
    }
}
