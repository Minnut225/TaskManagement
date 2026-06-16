package sdc.taskmanagement.common.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.jwt")
@Getter
@Setter
public class JwtProperties {

    private Access access;
    private Refresh refresh;

    @Getter
    @Setter
    public static class Access {
        private String secret;
        private int expiresIn;
    }

    @Getter @Setter
    public static class Refresh {
        private int expiresIn;
    }
}
