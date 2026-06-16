package sdc.taskmanagement.model;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import sdc.taskmanagement.entity.*;
import sdc.taskmanagement.enums.TaskStatus;

import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

public class TaskSpecification {

    private TaskSpecification() {
    }

    public static Specification<Task> hasNoDeletedAt() {
        return (root, query, cb) -> cb.isNull(root.get("deletedAt"));
    }

    public static Specification<Task> hasProjectId(UUID projectId) {
        return (root, query, cb) -> {
            if (projectId == null) return null;

            return cb.equal(root.get("project").get("id"), projectId);
        };
    }
    public static Specification<Task> hasTitle(String title) {
        return (root, query, cb) -> {
            if (title == null) return null;
            return cb.like(cb.lower(root.get("title")), "%" + title.toLowerCase() + "%");
        };
    }

    public static Specification<Task> hasStatus(String status) {
        return (root, query, cb) -> {
            if (status == null) return null;

            TaskStatus enumStatus;
            try {
                enumStatus = TaskStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                return null; // hoặc throw exception
            }

            return cb.equal(root.get("status"), enumStatus);
        };
    }

    public static Specification<Task> hasLabel(String label) {
        return (root, query, cb) -> {
            if (label == null || label.isBlank()) return null;

            query.distinct(true);

            Join<Task, Label> l = root.join("labels", JoinType.LEFT);

            return cb.like(cb.lower(l.get("name")),
                    "%" + label.toLowerCase() + "%");
        };
    }

    public static Specification<Task> hasAssignee(String assignee) {
        return (root, query, cb) -> {
            if (assignee == null || assignee.isBlank()) return null;

            query.distinct(true);

            Join<Task, TaskAssignment> ta = root.join("assignments", JoinType.LEFT);
            Join<TaskAssignment, ProjectMember> pm = ta.join("projectMember", JoinType.LEFT);
            Join<ProjectMember, User> u = pm.join("user", JoinType.LEFT);

            return cb.like(
                    cb.lower(u.get("username")),
                    "%" + assignee.toLowerCase() + "%"
            );
        };
    }

    public static Specification<Task> hasNoParent() {
        return (root, query, cb) -> cb.isNull(root.get("parentTask"));
    }

    public static Specification<Task> distinct() {
        return (root, query, cb) -> {
            query.distinct(true);
            return null;
        };
    }
}
