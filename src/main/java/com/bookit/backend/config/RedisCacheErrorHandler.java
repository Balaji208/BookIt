package com.bookit.backend.config;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;

@Slf4j
public class RedisCacheErrorHandler implements CacheErrorHandler {

    @Override
    public void handleCacheGetError(
            RuntimeException exception,
            Cache cache,
            Object key) {
        log.error(
                "Cache GET failed. Cache={}, Key={}. Falling back to database.",
                cache.getName(),
                key,
                exception
        );
    }

    @Override
    public void handleCachePutError(
            RuntimeException exception,
            Cache cache,
            Object key,
            @Nullable Object value) {
        log.error(
                "Cache PUT failed. Cache={}, Key={}. Returning database result.",
                cache.getName(),
                key,
                exception
        );
    }

    @Override
    public void handleCacheEvictError(
            RuntimeException exception,
            Cache cache,
            Object key) {
        log.error(
                "Cache EVICT failed. Cache={}, Key={}.",
                cache.getName(),
                key,
                exception
        );
    }

    @Override
    public void handleCacheClearError(
            RuntimeException exception,
            Cache cache) {
        log.error(
                "Cache CLEAR failed. Cache={}.",
                cache.getName(),
                exception
        );
    }
}
