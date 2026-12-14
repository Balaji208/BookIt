package com.bookit.backend.outbox.handler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class TheatreCacheInvalidationHandler {

    private final CacheManager cacheManager;

    public void handle(UUID theatreId) {

        log.info(
                "Processing theatre cache invalidation. theatreId={}",
                theatreId
        );

        Cache theatreCache = cacheManager.getCache("theatres");
        Cache theatreDetailsCache = cacheManager.getCache("theatreDetails");

        if (theatreCache == null || theatreDetailsCache == null) {
            throw new IllegalStateException(
                    "Required theatre caches are not configured"
            );
        }
        // Clear movie listing cache
        theatreCache.clear();

        // Evict individual movie details
        theatreDetailsCache.evictIfPresent(theatreId);

        log.info(
                "Theatre cache invalidation completed. theatreId={}",
                theatreId
        );
    }

}
