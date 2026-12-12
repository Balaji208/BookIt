package com.bookit.backend.outbox.service;

import com.bookit.backend.outbox.entity.OutboxEvent;
import com.bookit.backend.outbox.handler.MovieCacheInvalidationHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxEventDispatcher {

    private final MovieCacheInvalidationHandler movieCacheInvalidationHandler;

    public void dispatch(OutboxEvent event) {

        log.info(
                "Dispatching outbox event. eventId={}, eventType={}",
                event.getEventId(),
                event.getEventType()
        );

        switch (event.getEventType()) {

            case "MOVIE_CACHE_INVALIDATION" -> {
                UUID movieId = event.getAggregateId();
                movieCacheInvalidationHandler.handle(movieId);
            }

            default ->
                throw new IllegalArgumentException(
                        "Unsupported outbox event type" + event.getEventType()
                );

        }
    }
}
