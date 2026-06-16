package sdc.taskmanagement.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import sdc.taskmanagement.entity.EmailTemplate;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public CacheManager cacheManager() {

        SimpleCacheManager cacheManager = new SimpleCacheManager();

        // 🔹 Refresh Token Cache (7 ngày)
        CaffeineCache refreshTokenCache = new CaffeineCache(
                "refreshTokens",
                Caffeine.newBuilder()
                        .expireAfterWrite(7, TimeUnit.DAYS)
                        .maximumSize(10000)
                        .build()
        );

        // 🔹 Blacklist Cache (15 phút)
        CaffeineCache blacklistCache = new CaffeineCache(
                "blacklist",
                Caffeine.newBuilder()
                        .expireAfterWrite(15, TimeUnit.MINUTES)
                        .maximumSize(10000)
                        .build()
        );

        cacheManager.setCaches(List.of(refreshTokenCache, blacklistCache));

        return cacheManager;
    }

    /**
     * <PRE>
     * 1.Function name:
     *    emailTemplateCache
     *
     * 2.The outline:
     *         Create a Caffeine cache for resolved email templates.
     *
     * 3.Function explanation:
     *         - Limit the cache to 100 entries.
     *         - Expire entries 10 minutes after write.
     *         - Enable cache statistics for observation.
     *
     * 4.Remark:
     *         The cache is used directly by the email template service.
     *
     * </PRE>
     * @return thread-safe email template cache
     */
    @Bean(name = "emailTemplateCache")
    public Cache<String, EmailTemplate> emailTemplateCache() {
        return Caffeine.<String, EmailTemplate>newBuilder()
                .maximumSize(100)
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .recordStats()
                .build();
    }
}
