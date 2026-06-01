package com.finflow.wallet.transaction;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event emitted when a transaction settles. Consumed downstream for
 * notifications, analytics and reconciliation.
 */
public record TransactionEvent(
        UUID transactionId,
        String reference,
        TransactionType type,
        TransactionStatus status,
        UUID sourceWalletId,
        UUID destinationWalletId,
        long amountMinor,
        String currency,
        Instant occurredAt
) {
}
