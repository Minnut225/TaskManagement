/*
 * Demo project
 */
package tma.sample.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import tma.sample.common.enums.UserRole;
import tma.sample.common.enums.UserStatus;

/**
 * The Class UserDTO.
 */
@Getter
@Setter
@JsonInclude(value = Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserDTO {

    private UUID id;

    private String username;

    private String fullname;

    private String email;

    private String phone;

    private String password;

    private UserStatus status;

    private UserRole role;

}
