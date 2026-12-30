package com.placement.tracker.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CacheConfig {

    @Value("${app.cache.max-entries:500}")
    private int maxEntries;

    @Value("${app.cache.ttl-seconds:300}")
    private long ttlSeconds;

    @Bean
    public CacheManager cacheManager() {
        return new BoundedLruCacheManager(maxEntries, ttlSeconds);
    }
}
