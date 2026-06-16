package sdc.taskmanagement.dto.member;

import java.util.UUID;

/**
 * Request model for removing a member from project.
 * @version 1.0
 * @author Thanh
 */
public record RemoveMemberRequest(UUID projectMemberId) {
}
