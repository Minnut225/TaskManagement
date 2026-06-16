package sdc.taskmanagement.common.security;

import lombok.Setter;
import lombok.Getter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "security.authorization")
public class AuthorizationProperties {

    private List<Rule> rules;

    @Getter
    @Setter
    public static class Rule {
        private String path;
        private List<String> roles;
    }
}
