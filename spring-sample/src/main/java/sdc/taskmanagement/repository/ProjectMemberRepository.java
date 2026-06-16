package sdc.taskmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.enums.ProjectMemberRole;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository for project member relation checks.
 * @version 1.0
 * @author Thanh
 */
@Repository
public interface ProjectMemberRepository extends JpaRepository<ProjectMember, UUID>, JpaSpecificationExecutor<ProjectMember> {
    boolean existsByProject_IdAndUser_IdAndRoleAndDeletedAtIsNull(UUID projectId, UUID userId, ProjectMemberRole role);

    boolean existsByProject_IdAndUser_IdAndDeletedAtIsNull(UUID projectId, UUID userId);

    List<ProjectMember> findAllByProject_IdAndDeletedAtIsNull(UUID projectId);

    @Query("select distinct pm.user.email from ProjectMember pm where pm.project.id = :projectId and pm.deletedAt is null")
    List<String> findMemberEmailsByProjectId(@Param("projectId") UUID projectId);

    Optional<ProjectMember> findByUserIdAndProjectId(UUID id, UUID id1);

    Optional<ProjectMember> findByProject_IdAndUser_IdAndDeletedAtIsNull(UUID projectId, UUID userId);

    Optional<ProjectMember> findByIdAndProject_IdAndDeletedAtIsNull(UUID projectMemberId, UUID projectId);

    long countByProject_IdAndRoleAndDeletedAtIsNull(UUID projectId, ProjectMemberRole role);
}
