package sdc.taskmanagement.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTemplateCachePropertiesTest {

    @Test
    void shouldDefaultToFalse() {
        EmailTemplateCacheProperties properties = new EmailTemplateCacheProperties();

        assertThat(properties.isUseCache()).isFalse();
    }

    @Test
    void shouldSetAndGetUseCache() {
        EmailTemplateCacheProperties properties = new EmailTemplateCacheProperties();

        properties.setUseCache(true);
        assertThat(properties.isUseCache()).isTrue();

        properties.setUseCache(false);
        assertThat(properties.isUseCache()).isFalse();
    }
}
