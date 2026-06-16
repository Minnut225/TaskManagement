package sdc.taskmanagement.model;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.exception.BaseErrorCode;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.ProjectRepository;

import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Shared validator for project existence and manager/admin access checks.
 * @version 1.0
 * @author Thanh
 */
@Component
@RequiredArgsConstructor
public class ProjectAccessValidator {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final SecurityUtil securityUtil;

    /**
     * <PRE>
     * 1.Function name:
     *    getProjectOrThrow
     *
     * 2.The outline:
     *         Load active project by id.
     *
     * 3.Function explanation:
     *         Query project with deletedAt null condition and throw business exception when project is not found.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param notFoundCode error code for project not found
     * @return active project entity
     * @exception BusinessException when project does not exist
     */
    public Project getProjectOrThrow(UUID projectId, BaseErrorCode notFoundCode) {
        return projectRepository.findByIdAndDeletedAtIsNull(projectId)
                .orElseThrow(() -> new BusinessException(notFoundCode));
    }

    /**
     * <PRE>
     * 1.Function name:
     *    ensureProjectExists
     *
     * 2.The outline:
     *         Validate active project exists.
     *
     * 3.Function explanation:
     *         Reuse project lookup and discard entity value when only existence check is required.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param notFoundCode error code for project not found
     */
    public void ensureProjectExists(UUID projectId, BaseErrorCode notFoundCode) {
        getProjectOrThrow(projectId, notFoundCode);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    verifyProjectManagerOrAdminAccess
     *
     * 2.The outline:
    *         Validate admin or project-manager access.
     *
     * 3.Function explanation:
    *         Allow admin directly; otherwise verify active PROJECT_MANAGER membership of current user.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param accessDeniedCode error code for denied access
     * @exception BusinessException when current user has no access
     */
    public void verifyProjectManagerOrAdminAccess(UUID projectId, BaseErrorCode accessDeniedCode) {
        UserRole currentUserRole = securityUtil.getCurrentUserRoleFromToken();
        if (currentUserRole == UserRole.ADMIN) {
            return;
        }

        UUID currentUserId = securityUtil.getCurrentUserIdFromToken();
        boolean hasAccess = projectMemberRepository
                .existsByProject_IdAndUser_IdAndRoleAndDeletedAtIsNull(
                        projectId,
                        currentUserId,
                        ProjectMemberRole.PROJECT_MANAGER
                );

        if (!hasAccess) {
            throw new BusinessException(accessDeniedCode);
        }
    }
}

