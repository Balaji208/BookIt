package com.bookit.backend.notification.listener;

import com.bookit.backend.notification.event.MovieCatalogChangedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

@Slf4j
@Component
public class MovieCacheInvalidationListener {
    private final CacheManager cacheManager;

    public MovieCacheInvalidationListener(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void invalidateMovieCache(MovieCatalogChangedEvent event) {
        Cache movieCache = cacheManager.getCache("movies");
        Cache movieDetailsCache = cacheManager.getCache("movieDetails");
        UUID movieId = event.getMovieId();

        if(movieCache != null) {
            movieCache.clear();
            log.info("Movies cache cleared successfully for cache invalidation");
        }
        if(movieDetailsCache != null) {
            movieDetailsCache.evict(movieId);
            log.info("Movie details cache cleared successfully for cache invalidation");
        }
    }

}
