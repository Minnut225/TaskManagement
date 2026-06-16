package sdc.taskmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import sdc.taskmanagement.entity.TaskAssignment;
import sdc.taskmanagement.model.TaskAssignmentId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskAssignmentRepository extends JpaRepository<TaskAssignment, TaskAssignmentId> {

    @Query("""
                SELECT ta FROM TaskAssignment ta
                JOIN FETCH ta.projectMember pm
                JOIN FETCH pm.user u
                WHERE ta.task.id = :taskId
            """)
    List<TaskAssignment> findByTaskId(
            @Param("taskId") UUID taskId);

    boolean existsByTaskIdAndProjectMemberId(UUID taskId, UUID projectMemberId);

    Optional<TaskAssignment> findByTaskIdAndProjectMemberId(UUID taskId, UUID projectMemberId);
}
