package sdc.taskmanagement.dto.user;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Common DTO representing creator/owner information for project responses.
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserSummary {
    private UUID id;
    private String fullname;
}
