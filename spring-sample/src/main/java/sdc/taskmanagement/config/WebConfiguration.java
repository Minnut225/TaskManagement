package sdc.taskmanagement.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

/**
 * Configuration for web-related beans including ObjectMapper settings.
 * @version 1.0
 * @author Thanh
 */
@Configuration
public class WebConfiguration {

    /**
     * <PRE>
     * 1.Function name:
     *    objectMapper
     *
     * 2.The outline:
     *         Configure ObjectMapper to fail on unknown properties.
     *
     * 3.Function explanation:
     *         - Sets FAIL_ON_UNKNOWN_PROPERTIES to true to reject extra JSON fields during deserialization
     *         - This ensures that schema validation can catch invalid request payloads
     *         - Deserialization errors are caught by GlobalExceptionHandler and converted to 400 responses
     *
     * 4.Remark:
     *         This configuration ensures proper error handling for malformed requests.
     *
     * </PRE>
     * @return configured ObjectMapper bean
     */
    @Bean
    public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
        ObjectMapper mapper = builder.build();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, true);
        return mapper;
    }
}
