package sdc.taskmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.User;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for project persistence and specification-based search queries.
 * @version 1.0
 * @author Thanh
 */
@Repository
public interface ProjectRepository extends JpaRepository<Project, UUID>, JpaSpecificationExecutor<Project> {
        Optional<Project> findByIdAndDeletedAtIsNull(UUID id);
        boolean existsByNameAndDeletedAtIsNull(String name);
        boolean existsByNameAndIdNotAndDeletedAtIsNull(String name, UUID id);
        boolean existsByNameAndCreatedByAndDeletedAtIsNull(String name, User createdBy);
}
