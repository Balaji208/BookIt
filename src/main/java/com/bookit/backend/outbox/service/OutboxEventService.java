package com.bookit.backend.outbox.service;

import com.bookit.backend.outbox.entity.OutboxEvent;
import com.bookit.backend.outbox.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxEventService {

    @Autowired
    private final OutboxEventRepository outboxEventRepository;

    public void saveMovieCacheInvalidationEvent(UUID movieId) {
        OutboxEvent event = new OutboxEvent();

        event.setEventType("MOVIE_CACHE_INVALIDATION");
        event.setAggregateType("MOVIE");
        event.setAggregateId(movieId);

        event.setPayload(
                "{\"movieId\":\"" + movieId + "\"}"
        );
        event.setStatus("PENDING");
        outboxEventRepository.save(event);
    }
}
