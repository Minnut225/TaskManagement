package sdc.taskmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import sdc.taskmanagement.entity.TaskLabel;
import sdc.taskmanagement.model.TaskLabelId;

import java.util.List;
import java.util.UUID;

/**
 * Repository for task-label mapping operations.
 * @version 1.0
 * @author Thanh
 */
@Repository
public interface TaskLabelRepository extends JpaRepository<TaskLabel, TaskLabelId> {

    boolean existsByTask_IdAndLabel_Id(UUID taskId, UUID labelId);
    void deleteByTask_IdAndLabel_Id(UUID taskId, UUID labelId);
    @Query("""
        SELECT tl FROM TaskLabel tl
        JOIN FETCH tl.label l
        WHERE tl.task.id = :taskId
    """)
    List<TaskLabel> findByTaskId(UUID taskId);
}
