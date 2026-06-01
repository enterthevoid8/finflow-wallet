package com.finflow.wallet.transaction;

import com.finflow.wallet.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Append-only ledger row. Every transaction produces one or more entries; the
 * sum of DEBIT and CREDIT amounts for a transaction always nets to zero, giving
 * a tamper-evident audit trail.
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "ledger_entries", indexes = {
        @Index(name = "ix_ledger_wallet", columnList = "wallet_id"),
        @Index(name = "ix_ledger_transaction", columnList = "transaction_id")
})
public class LedgerEntry extends BaseEntity {

    @Column(name = "transaction_id", nullable = false, updatable = false)
    private UUID transactionId;

    @Column(name = "wallet_id", nullable = false, updatable = false)
    private UUID walletId;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 10, updatable = false)
    private LedgerDirection direction;

    @Column(name = "amount_minor", nullable = false, updatable = false)
    private long amountMinor;

    /** Wallet balance immediately after this posting, for fast statement rendering. */
    @Column(name = "balance_after_minor", nullable = false, updatable = false)
    private long balanceAfterMinor;
}
