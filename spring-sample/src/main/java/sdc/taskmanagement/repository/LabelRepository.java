package sdc.taskmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import sdc.taskmanagement.entity.Label;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for label persistence operations.
 * @version 1.0
 * @author Thanh
 */
@Repository
public interface LabelRepository extends JpaRepository<Label, UUID> {
    List<Label> findAllByProject_IdOrderByCreatedAtAsc(UUID projectId);

    Optional<Label> findByIdAndProject_Id(UUID labelId, UUID projectId);

    boolean existsByProject_IdAndNameIgnoreCase(UUID projectId, String name);

    boolean existsByProject_IdAndNameIgnoreCaseAndIdNot(UUID projectId, String name, UUID labelId);
}
