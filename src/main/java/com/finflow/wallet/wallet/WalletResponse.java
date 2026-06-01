package com.finflow.wallet.wallet;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Public projection of a wallet, exposing balance in major units. */
public record WalletResponse(
        UUID id,
        UUID userId,
        String currency,
        BigDecimal balance,
        long balanceMinor,
        WalletStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
