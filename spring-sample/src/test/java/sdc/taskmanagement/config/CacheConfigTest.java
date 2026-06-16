package sdc.taskmanagement.config;

import com.github.benmanes.caffeine.cache.Cache;

import sdc.taskmanagement.entity.EmailTemplate;

import org.junit.jupiter.api.Test;
import org.springframework.cache.support.SimpleCacheManager;

import static org.assertj.core.api.Assertions.assertThat;

class CacheConfigTest {

    private final CacheConfig config = new CacheConfig();

    @Test
    void cacheManager_shouldContainRefreshTokensAndBlacklistCaches() {
        SimpleCacheManager cacheManager = (SimpleCacheManager) config.cacheManager();

        assertThat(cacheManager).isNotNull();
        cacheManager.afterPropertiesSet();
        assertThat(cacheManager.getCacheNames())
                .containsExactlyInAnyOrder("refreshTokens", "blacklist");
    }

    @Test
    void emailTemplateCache_shouldCreateBeanWithCorrectConfiguration() {
        Cache<String, EmailTemplate> cache = config.emailTemplateCache();

        assertThat(cache).isNotNull();
        assertThat(cache.policy().eviction()).isPresent();
    }
}
