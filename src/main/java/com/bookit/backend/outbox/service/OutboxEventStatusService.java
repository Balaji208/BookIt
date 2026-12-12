package com.bookit.backend.outbox.service;

import com.bookit.backend.exception.ResourceNotFoundException;
import com.bookit.backend.outbox.entity.OutboxEvent;
import com.bookit.backend.outbox.entity.OutboxEventStatus;
import com.bookit.backend.outbox.repository.OutboxEventRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/*
    Its responsibility will be to update the event's
    status inside a database transaction.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxEventStatusService {

    private final OutboxEventRepository outboxEventRepository;
    private static final int MAX_RETRIES = 5;
    private static final long INITIAL_RETRY_DELAY_SECONDS = 5;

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
        event.setProcessingStartedAt(null);
    }

    @Transactional
    public void scheduleRetry(UUID eventId, Exception exception) {

        OutboxEvent event = outboxEventRepository.findById(eventId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Event not found for id : " + eventId
                        )
                );

        int retryCount = event.getRetryCount() + 1;
        event.setRetryCount(retryCount);

        event.setLastError(exception.getMessage());

        if(retryCount >= MAX_RETRIES) {
            event.setStatus(OutboxEventStatus.FAILED.name());
            log.error(
                    "Outbox event permanently failed. eventId={}, retryCount={}",
                    eventId,
                    retryCount
            );
            event.setProcessingStartedAt(null);
            return;
        }

        long delaySeconds =
                INITIAL_RETRY_DELAY_SECONDS * (long) Math.pow(2, retryCount - 1);
        event.setStatus(OutboxEventStatus.PENDING.name());

        event.setNextAttemptAt(
                Instant.now().plusSeconds(delaySeconds)
        );

        event.setProcessingStartedAt(null);

        log.warn(
                "Outbox event retry scheduled. eventId={}, retryCount={}, nextAttemptAt={}",
                eventId,
                retryCount,
                event.getNextAttemptAt()
        );
    }
}
