package com.bookit.backend.outbox.repository;

import com.bookit.backend.outbox.entity.OutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {


    @Query("""
        SELECT event
        FROM OutboxEvent event
        WHERE event.status = :status
          AND event.nextAttemptAt <= :currentTime
        ORDER BY event.createdAt ASC
        """)
    List<OutboxEvent> findReadyEvents(
            @Param("status") String status,
            @Param("currentTime") Instant currentTime,
            Pageable pageable
    );

    @Query(value = """
        SELECT *
        FROM outbox_events
        WHERE status = 'PENDING'
          AND next_attempt_at <= CURRENT_TIMESTAMP
        ORDER BY created_at ASC
        LIMIT :batchSize
        FOR UPDATE SKIP LOCKED
        """, nativeQuery = true)
    List<OutboxEvent> claimPendingEvents(
            @Param("batchSize") int batchSize
    );

    @Modifying
    @Query(value = """
    UPDATE outbox_events
    SET status = 'PENDING',
        processing_started_at = NULL,
        next_attempt_at = CURRENT_TIMESTAMP
    WHERE status = 'PROCESSING'
      AND processing_started_at < :cutoff
    """, nativeQuery = true)
    int recoverStuckEvents(@Param("cutoff") Instant cutoff);


}
