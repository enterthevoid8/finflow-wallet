package com.finflow.wallet.outbox;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Thin wrapper around the Kafka send so that Resilience4j's {@code @Retry} and
 * {@code @CircuitBreaker} advice actually applies. (Annotations on a method
 * invoked from within the same bean are bypassed by Spring's proxy, so the
 * relay lives in its own component and is injected into {@link OutboxPublisher}.)
 */
@Component
@RequiredArgsConstructor
public class EventRelay {

    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${finflow.kafka.transaction-topic}")
    private String transactionTopic;

    @Retry(name = "kafkaPublish")
    @CircuitBreaker(name = "kafkaPublish")
    public void send(OutboxEvent event) {
        // Keying by aggregate id preserves per-wallet ordering across partitions.
        kafkaTemplate.send(transactionTopic, event.getAggregateId().toString(), event.getPayload());
    }
}
