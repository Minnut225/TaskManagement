package sdc.taskmanagement.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.enums.UserStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * User detail response.
 * 
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserDetailResponse {

    private UUID id;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private UserStatus status;
    private UserRole role;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private OffsetDateTime deletedAt;
}
