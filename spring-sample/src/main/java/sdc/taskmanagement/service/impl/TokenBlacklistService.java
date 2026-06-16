package sdc.taskmanagement.service.impl;

import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

@Service
public class TokenBlacklistService {

    private final TokenBlacklistService self;

    public TokenBlacklistService(@Lazy TokenBlacklistService self) {
        this.self = self;
    }

    @CachePut(value = "blacklist", key = "#token")
    public String blacklist(String token) {
        return token;
    }

    @Cacheable(value = "blacklist", key = "#token")
    public String get(String token) {
        return null;
    }

    public boolean isBlacklisted(String token) {
        return self.get(token) != null;
    }
}
