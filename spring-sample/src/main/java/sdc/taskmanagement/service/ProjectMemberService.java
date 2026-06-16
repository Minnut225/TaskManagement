package sdc.taskmanagement.service;

import java.util.UUID;

import sdc.taskmanagement.dto.member.AddProjectMemberRequest;
import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.RemoveMemberRequest;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.dto.member.UpdateMemberRoleRequest;

/**
 * Service contract for project member APIs.
 * @version 1.0
 * @author Thanh
 */
public interface ProjectMemberService {

    /**
     * <PRE>
     * 1.Function name:
     *    addProjectMember
     *
     * 2.The outline:
     *         Add a member into project.
     *
     * 3.Function explanation:
     *         Receive project and member data then delegate to implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request add member request
     * @return added member payload
     */
    ProjectMemberData addProjectMember(UUID projectId, AddProjectMemberRequest request);

    /**
     * <PRE>
     * 1.Function name:
     *    updateMemberRole
     *
     * 2.The outline:
     *         Update role for a member in project.
     *
     * 3.Function explanation:
     *         Receive project/member identities and new role then delegate to implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param userId target user id
     * @param request update role request
     * @return updated member payload
     */
    ProjectMemberData updateMemberRole(UUID projectId, UUID userId, UpdateMemberRoleRequest request);

    /**
     * <PRE>
     * 1.Function name:
     *    removeMember
     *
     * 2.The outline:
     *         Remove member from project.
     *
     * 3.Function explanation:
     *         Receive project/member identities and optional legacy body for compatibility.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param userId target user id
     * @param request optional legacy remove request
     */
    void removeMember(UUID projectId, UUID userId, RemoveMemberRequest request);

    /**
     * <PRE>
     * 1.Function name:
     *    leaveProject
     *
     * 2.The outline:
     *         Allow authenticated member to leave project.
     *
     * 3.Function explanation:
     *         Receive project identity and perform leave flow for current user in implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     */
    void leaveProject(UUID projectId);

    /**
     * <PRE>
     * 1.Function name:
     *    searchMembers
     *
     * 2.The outline:
     *         Search members in project.
     *
     * 3.Function explanation:
     *         Receive project id and search request then delegate to implementation.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param projectId target project id
     * @param request search request
     * @return member search payload
     */
    SearchMembersResponse searchMembers(UUID projectId, SearchMembersRequest request);
}
