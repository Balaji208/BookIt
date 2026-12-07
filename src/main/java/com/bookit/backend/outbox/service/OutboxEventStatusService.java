package com.bookit.backend.outbox.service;

import com.bookit.backend.exception.ResourceNotFoundException;
import com.bookit.backend.outbox.entity.OutboxEvent;
import com.bookit.backend.outbox.entity.OutboxEventStatus;
import com.bookit.backend.outbox.repository.OutboxEventRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/*
    Its responsibility will be to update the event's
    status inside a database transaction.
 */
@Service
@RequiredArgsConstructor
public class OutboxEventStatusService {

    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public void markAsProcessed(UUID eventId) {

        OutboxEvent event = outboxEventRepository
                .findById(eventId)
                .orElseThrow( () ->
                        new ResourceNotFoundException(
                                "OutboxEvent",
                                "eventId",
                                eventId
                        )
                );

        event.setStatus(OutboxEventStatus.PROCESSED.name());
        event.setProcessedAt(Instant.now());
        event.setLastError(null);
    }
}
