package sdc.taskmanagement.dto.user;

import lombok.Setter;
import lombok.Getter;

@Getter
@Setter
public class UpdateUserRequest {

    private String username;
    private String email;
    private String fullname;
    private String phone;

}
