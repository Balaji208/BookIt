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


//    @Scheduled(fixedDelay = 5000)
    public void processPendingEvents() {
        log.debug("Outbox polling started");

        var events = outboxClaimService.claimPendingEvents(100);

        if(events.isEmpty()) {
            log.info("No pending outbox events found");
            return;
        }
        log.info("Retrieved {} events for processing", events.size());

        for(OutboxEvent event : events) {

            try {
                log.info(
                        "Processing outbox event. eventId={}, eventType={}",
                        event.getEventId(),
                        event.getEventType()
                );

                outboxEventDispatcher.dispatch(event);
                outboxEventStatusService.markAsProcessed(event.getEventId());
            }
            catch (Exception e) {
                log.error(
                        "Failed to process outbox event. eventId={}",
                        event.getEventId(),
                        e
                );
                outboxEventStatusService.scheduleRetry(
                        event.getEventId(),
                        e
                );
            }


        }
    }
}
