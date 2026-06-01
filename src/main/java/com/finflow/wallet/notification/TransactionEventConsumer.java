package com.finflow.wallet.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.finflow.wallet.common.MoneyUtil;
import com.finflow.wallet.transaction.TransactionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consumes settled-transaction events and materialises notifications. The
 * listener is idempotent (keyed on transaction id) so the outbox's at-least-once
 * delivery cannot create duplicates.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionEventConsumer {

    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "${finflow.kafka.transaction-topic}",
            groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void onTransactionEvent(String payload) {
        TransactionEvent event = deserialize(payload);
        if (event == null || notificationRepository.existsByTransactionId(event.transactionId())) {
            return;
        }
        Notification notification = Notification.builder()
                .walletId(event.sourceWalletId() != null ? event.sourceWalletId() : event.destinationWalletId())
                .transactionId(event.transactionId())
                .message(buildMessage(event))
                .read(false)
                .build();
        notificationRepository.save(notification);
        log.info("Notification stored for transaction {}", event.reference());
    }

    private String buildMessage(TransactionEvent event) {
        String amount = MoneyUtil.toMajor(event.amountMinor()).toPlainString();
        return switch (event.type()) {
            case DEPOSIT -> "Your wallet was credited with %s %s".formatted(amount, event.currency());
            case WITHDRAWAL -> "You withdrew %s %s from your wallet".formatted(amount, event.currency());
            case TRANSFER -> "Transfer of %s %s completed (ref %s)"
                    .formatted(amount, event.currency(), event.reference());
        };
    }

    private TransactionEvent deserialize(String payload) {
        try {
            return objectMapper.readValue(payload, TransactionEvent.class);
        } catch (Exception ex) {
            log.error("Failed to deserialize transaction event: {}", payload, ex);
            return null;
        }
    }
}
