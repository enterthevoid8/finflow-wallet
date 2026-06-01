package com.finflow.wallet.transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Public projection of a transaction. */
public record TransactionResponse(
        UUID id,
        String reference,
        TransactionType type,
        TransactionStatus status,
        UUID sourceWalletId,
        UUID destinationWalletId,
        BigDecimal amount,
        long amountMinor,
        String currency,
        String description,
        Instant createdAt
) {
}
