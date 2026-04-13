package tma.sample.service.user.impl;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import tma.sample.dto.user.UserSearchRequest;
import tma.sample.entity.User;

import java.util.ArrayList;
import java.util.List;

public class UserSpecification {

    public static Specification<User> build(UserSearchRequest request) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // keyword (search username OR email)
            if (request.getKeyword() != null && !request.getKeyword().isEmpty()) {
                String keyword = "%" + request.getKeyword().toLowerCase() + "%";
                predicates.add(
                        cb.or(
                                cb.like(cb.lower(root.get("username")), keyword),
                                cb.like(cb.lower(root.get("email")), keyword)
                        )
                );
            }

            // filters
            if (request.getFilters() != null) {
                var f = request.getFilters();

                if (f.getEmail() != null) {
                    predicates.add(cb.equal(root.get("email"), f.getEmail()));
                }

                if (f.getUsername() != null) {
                    predicates.add(cb.equal(root.get("username"), f.getUsername()));
                }

                if (f.getRole() != null) {
                    predicates.add(cb.equal(root.get("role"), f.getRole()));
                }

                if (f.getIsActive() != null) {
                    predicates.add(cb.equal(root.get("isActive"), f.getIsActive()));
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
