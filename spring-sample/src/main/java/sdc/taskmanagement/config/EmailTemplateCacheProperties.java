package sdc.taskmanagement.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Email template cache feature flag properties.
 * @version 1.0
 * @author Thanh
 */
@Component
@ConfigurationProperties(prefix = "email.template")
@Getter
@Setter
public class EmailTemplateCacheProperties {

    private boolean useCache;
}