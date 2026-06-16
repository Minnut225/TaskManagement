package sdc.taskmanagement.model;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import sdc.taskmanagement.dto.user.UserSearchRequest;
import sdc.taskmanagement.entity.User;

import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class UserSpecification {

    private UserSpecification() {
        // Utility class, prevent instantiation
    }

    public static Specification<User> build(UserSearchRequest request) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            addKeywordPredicate(root, cb, predicates, request.getKeyword());
            addFilterPredicates(root, cb, predicates, request.getFilters());

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static void addKeywordPredicate(Root<User> root, CriteriaBuilder cb, List<Predicate> predicates, String keyword) {
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            predicates.add(
                    cb.or(
                            cb.like(cb.lower(root.get("username")), pattern),
                            cb.like(cb.lower(root.get("email")), pattern)
                    )
            );
        }
    }

    private static void addFilterPredicates(Root<User> root, CriteriaBuilder cb, List<Predicate> predicates, UserSearchRequest.Filters filters) {
        if (filters == null) {
            return;
        }

        if (filters.getEmail() != null && !filters.getEmail().isBlank()) {
            predicates.add(cb.equal(root.get("email"), filters.getEmail().trim()));
        }

        if (filters.getUsername() != null && !filters.getUsername().isBlank()) {
            predicates.add(cb.equal(root.get("username"), filters.getUsername().trim()));
        }

        if (filters.getRole() != null) {
            predicates.add(cb.equal(root.get("role"), filters.getRole()));
        }

        if (filters.getIsActive() != null) {
            predicates.add(cb.equal(root.get("isActive"), filters.getIsActive()));
        }
    }
}
