package tma.sample.common.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "security.authorization")
public class AuthorizationProperties {

    private List<Rule> rules;

    @Data
    public static class Rule {
        private String path;
        private List<String> roles;
    }
}
