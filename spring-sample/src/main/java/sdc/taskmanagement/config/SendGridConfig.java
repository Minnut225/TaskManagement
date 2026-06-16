package sdc.taskmanagement.config;

import com.sendgrid.SendGrid;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SendGrid bean configuration.
 * @version 1.0
 * @author Thanh
 */
@Configuration
public class SendGridConfig {

    /**
     * <PRE>
     * 1.Function name:
     *    sendGrid
     *
     * 2.The outline:
     *         Create SendGrid API client bean.
     *
     * 3.Function explanation:
     *         - Read API key from bound properties.
     *         - Build SendGrid client.
     *         - Register bean in Spring context.
     *
     * 4.Remark:
     *         API key can be empty in local environments where sending is not used.
     *
     * </PRE>
     * @param properties sendgrid properties
     * @return configured SendGrid client
     */
    @Bean
    public SendGrid sendGrid(SendGridProperties properties) {
        return new SendGrid(properties.getApiKey());
    }
}

