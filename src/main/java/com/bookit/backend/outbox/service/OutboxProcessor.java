package com.bookit.backend.outbox.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;

@RequiredArgsConstructor
@Slf4j
public class OutboxProcessor {
    private final OutboxClaimService outboxClaimService;

//    @Scheduled(fixedDelay = 5000)
    public void processPendingEvents() {
        log.debug("Outbox polling started");

        var events = outboxClaimService.claimPendingEvents(100);

        if(events.isEmpty()) {
            log.info("No pending outbox events found");
            return;
        }
        log.info("Retrieved {} events for processing", events.size());
    }
}
