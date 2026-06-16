package sdc.taskmanagement.config;

import org.junit.jupiter.api.Test;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.servlet.config.annotation.CorsRegistration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import static org.assertj.core.api.Assertions.assertThat;

class CorsConfigTest {

    private final CorsConfig config = new CorsConfig();

    @Test
    void corsConfigurer_shouldRegisterCorsMappingForAllPaths() {
        WebMvcConfigurer configurer = config.corsConfigurer();

        assertThat(configurer).isNotNull();

        TestCorsRegistry registry = new TestCorsRegistry();
        configurer.addCorsMappings(registry);

        CorsConfiguration corsConfig = registry.getCorsConfiguration("/**");
        assertThat(corsConfig).isNotNull();
        assertThat(corsConfig.getAllowedOrigins()).contains("http://localhost:5173");
        assertThat(corsConfig.getAllowedMethods()).contains("GET", "POST", "PUT", "DELETE", "OPTIONS");
        assertThat(corsConfig.getAllowedHeaders()).contains("*");
    }

    /**
     * Test subclass that exposes protected getCorsConfiguration for verification.
     */
    private static class TestCorsRegistry extends CorsRegistry {
        @Override
        public CorsRegistration addMapping(String pathPattern) {
            return super.addMapping(pathPattern);
        }

        public CorsConfiguration getCorsConfiguration(String pathPattern) {
            return super.getCorsConfigurations().get(pathPattern);
        }
    }
}
