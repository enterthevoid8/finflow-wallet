package com.finflow.wallet.outbox;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Polls the outbox table and relays pending events to Kafka via {@link EventRelay}
 * (which carries the Resilience4j retry + circuit-breaker advice). Unpublished
 * rows remain PENDING and are retried on the next tick, giving at-least-once
 * delivery without a dual-write race between the database and the broker.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private static final int BATCH_SIZE = 100;
    private static final int MAX_ATTEMPTS = 10;

    private final OutboxEventRepository outboxRepository;
    private final EventRelay eventRelay;

    @Scheduled(fixedDelayString = "${finflow.outbox.poll-interval-ms:2000}")
    @Transactional
    public void relayPendingEvents() {
        List<OutboxEvent> batch = outboxRepository.findBatchForPublishing(
                OutboxStatus.PENDING, PageRequest.of(0, BATCH_SIZE));
        if (batch.isEmpty()) {
            return;
        }
        log.debug("Relaying {} outbox event(s)", batch.size());
        for (OutboxEvent event : batch) {
            try {
                eventRelay.send(event);
                event.setStatus(OutboxStatus.PUBLISHED);
            } catch (Exception ex) {
                event.setAttempts(event.getAttempts() + 1);
                if (event.getAttempts() >= MAX_ATTEMPTS) {
                    event.setStatus(OutboxStatus.FAILED);
                    log.error("Outbox event {} exhausted retries; marking FAILED",
                            event.getId(), ex);
                } else {
                    log.warn("Failed to publish outbox event {} (attempt {})",
                            event.getId(), event.getAttempts(), ex);
                }
            }
        }
    }
}
