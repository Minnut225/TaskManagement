package sdc.taskmanagement.service;

import java.util.UUID;

import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;

/**
 * Service contract for project member read operations.
 * @version 1.0
 * @author Thanh
 */
public interface ProjectMemberQueryService {

    SearchMembersResponse searchMembers(UUID projectId, SearchMembersRequest request);
}
