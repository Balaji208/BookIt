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
public class MovieCacheInvalidationHandler {

    private final CacheManager cacheManager;

    public void handle(UUID movieId) {

        log.info(
                "Processing movie cache invalidation. movieId={}",
                movieId
        );
        Cache movieCache = cacheManager.getCache("movies");
        Cache movieDetailsCache = cacheManager.getCache("movieDetails");

        if (movieCache == null || movieDetailsCache == null) {
            throw new IllegalStateException(
                    "Required movie caches are not configured"
            );
        }
        // Clear movie listing cache
        movieCache.clear();

        // Evict individual movie details
        movieDetailsCache.evictIfPresent(movieId);

        log.info(
                "Movie cache invalidation completed. movieId={}",
                movieId
        );

    }
}
