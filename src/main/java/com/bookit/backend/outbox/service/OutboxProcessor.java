package com.bookit.backend.outbox.service;

import com.bookit.backend.outbox.entity.OutboxEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxProcessor {

    private final OutboxClaimService outboxClaimService;

    private final OutboxEventDispatcher outboxEventDispatcher;

    private final OutboxEventStatusService outboxEventStatusService;

    private final OutboxRecoveryService outboxRecoveryService;



//    @Scheduled(fixedDelay = 5000)
    public void processPendingEvents() {

        log.debug("Outbox polling started");

        // Step 1: Recover events stuck in PROCESSING
        outboxRecoveryService.recoverStuckEvents();

        // Step 2: Claim pending events
        var events = outboxClaimService.claimPendingEvents(100);

        if (events.isEmpty()) {
            log.debug("No pending outbox events found");
            return;
        }

        log.info("Retrieved {} events for processing", events.size());

        // Step 3: Dispatch and record outcome
        for (OutboxEvent event : events) {

            try {
                outboxEventDispatcher.dispatch(event);

                outboxEventStatusService.markAsProcessed(event.getEventId());

            } catch (Exception exception) {

                log.error(
                        "Failed to process outbox event. eventId={}",
                        event.getEventId(),
                        exception
                );

                outboxEventStatusService.scheduleRetry(
                        event.getEventId(),
                        exception
                );
            }
        }
    }

}
