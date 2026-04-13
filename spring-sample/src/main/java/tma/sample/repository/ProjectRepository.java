package tma.sample.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import tma.sample.entity.Project;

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
}

