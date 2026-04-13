/*
 * Demo project
 */
package tma.sample.dto.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import lombok.Getter;
import lombok.Setter;
import tma.sample.common.enums.UserRole;
import tma.sample.common.enums.UserStatus;

import java.util.UUID;

/**
 * The Class UserDTO.
 */
@JsonInclude(value = Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public record AuthUserDTO (

     UUID id,
     String username,
     String email

) {

}
