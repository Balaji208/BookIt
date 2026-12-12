package com.bookit.backend.outbox.service;

import com.bookit.backend.outbox.entity.OutboxEvent;
import com.bookit.backend.outbox.repository.OutboxEventRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/*
    This service will be responsible for safely claiming pending events from PostgreSQL
    so that multiple BookIt instances don't process the same event simultaneously.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxClaimService {

    private final OutboxEventRepository outboxEventRepository;

    // Why @Transactional? Our repository query uses: FOR UPDATE SKIP LOCKED
    @Transactional
    public List<OutboxEvent> claimPendingEvents(int batchSize) {
        log.debug("Claiming pending outbox events. batchSize={}", batchSize);

        List<OutboxEvent> events =
                outboxEventRepository.claimPendingEvents(batchSize);

        events.forEach(event -> {
                event.setStatus("PROCESSING");
                event.setProcessingStartedAt(Instant.now());
            }
        );

        log.info("Claimed {} outbox events", events.size());

        return events;
    }
}
