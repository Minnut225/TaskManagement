package sdc.taskmanagement.dto.member;

import java.util.List;

import sdc.taskmanagement.common.response.metadata.ResponsePagination;

/**
 * Response model for searching project members.
 * @version 1.0
 * @author Thanh
 */
public record SearchMembersResponse(
    List<Member> items,
    ResponsePagination pagination
) {
    public record Member(
        String id,
        String projectId,
        String userId,
        String role,
        String joinedAt
    ) {}
}
