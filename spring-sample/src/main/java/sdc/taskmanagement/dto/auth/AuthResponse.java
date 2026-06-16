package sdc.taskmanagement.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private int expiresIn;
    private String tokenType = "Bearer";
    private Boolean mustChangePassword;
    private AuthUserDTO user;

    public AuthResponse(String accessToken, String refreshToken, int expiresIn, AuthUserDTO user, Boolean mustChangePassword){
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.user = user;
        this.mustChangePassword = mustChangePassword;
    }
}
