package sdc.taskmanagement.service.impl;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Service
public class RefreshTokenService {

    @CachePut(value = "refreshTokens", key = "#userId")
    public String save(String userId, String token) {
        return token;
    }

    @Cacheable(value = "refreshTokens", key = "#userId")
    public String get(String userId) {
        return null;
    }

    @CacheEvict(value = "refreshTokens", key = "#userId")
    public void delete(String userId) {
        // No implementation needed, annotation handles cache eviction
    }
}
