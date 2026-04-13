package tma.sample.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tma.sample.common.enums.ProjectMemberRole;
import tma.sample.entity.ProjectMember;

import java.util.List;
import java.util.UUID;

/**
 * Repository for project member relation checks.
 * @version 1.0
 * @author Thanh
 */
@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, UUID> {
    boolean existsByProject_IdAndUser_IdAndRoleAndDeletedAtIsNull(UUID projectId, UUID userId, ProjectMemberRole role);

    List<ProjectMember> findAllByProject_IdAndDeletedAtIsNull(UUID projectId);
}


