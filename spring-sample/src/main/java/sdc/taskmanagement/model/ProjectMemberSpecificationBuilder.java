package sdc.taskmanagement.model;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.entity.ProjectMember;

import java.util.Locale;
import java.util.UUID;

/**
 * Builds JPA specifications for project member search queries.
 * @version 1.0
 * @author Thanh
 */
@Component
public class ProjectMemberSpecificationBuilder {

    public Specification<ProjectMember> buildSpecification(UUID projectId, SearchMembersRequest request) {
        return (root, query, cb) -> {
            var predicate = cb.and(
                    cb.isNull(root.get("deletedAt")),
                    cb.equal(root.get("project").get("id"), projectId)
            );

            if (request != null && StringUtils.hasText(request.keywords())) {
                String keyword = "%" + request.keywords().trim().toLowerCase(Locale.ROOT) + "%";
                predicate = cb.and(predicate, cb.or(
                        cb.like(cb.lower(root.get("user").get("username")), keyword),
                        cb.like(cb.lower(root.get("user").get("fullName")), keyword),
                        cb.like(cb.lower(root.get("user").get("email")), keyword)
                ));
            }

            if (request != null && request.filter() != null && request.filter().joinedFrom() != null) {
                predicate = cb.and(predicate,
                        cb.greaterThanOrEqualTo(root.get("joinedAt"), request.filter().joinedFrom()));
            }

            if (request != null && request.filter() != null && request.filter().joinedTo() != null) {
                predicate = cb.and(predicate,
                        cb.lessThanOrEqualTo(root.get("joinedAt"), request.filter().joinedTo()));
            }

            return predicate;
        };
    }
}
