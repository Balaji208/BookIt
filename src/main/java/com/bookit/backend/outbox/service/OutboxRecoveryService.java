package com.bookit.backend.outbox.service;

import com.bookit.backend.outbox.repository.OutboxEventRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutboxRecoveryService {

    private final OutboxEventRepository outboxEventRepository;

    @Transactional
    public void recoverStuckEvents() {
        Instant cutoff = Instant.now().minus(5, ChronoUnit.MINUTES);

        int recoveredCount =
                outboxEventRepository.recoverStuckEvents(cutoff);

        if(recoveredCount > 0) {
            log.warn(
                    "Recovered {} stuck outbox events",
                    recoveredCount
            );
        }
    }
}
