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

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void invalidateMovieCache(MovieCatalogChangedEvent event) {

        UUID movieId = event.getMovieId();

        log.info(
                "Movie cache invalidation event received. movieId={}",
                movieId
        );

        try {
            Cache movieDetailsCache = cacheManager.getCache("movieDetails");

            log.info(
                    "Movie details cache retrieved: {}",
                    movieDetailsCache != null
            );

            if (movieDetailsCache != null) {

                log.info("Attempting movie details cache eviction. movieId={}", movieId);

                movieDetailsCache.evict(movieId);

                log.info("Movie details cache eviction completed. movieId={}", movieId);
            }

        } catch (RuntimeException exception) {

            log.error(
                    "Failed to evict movie details cache. movieId={}",
                    movieId,
                    exception
            );
        }
    }

}
