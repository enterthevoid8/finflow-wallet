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
 * Immutable header record for a money movement. The {@code idempotencyKey}
 * column carries a unique constraint, so a retried request with the same key
 * cannot create a duplicate transaction.
 */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "wallet_transactions", indexes = {
        @Index(name = "ix_txn_reference", columnList = "reference", unique = true),
        @Index(name = "ix_txn_idempotency_key", columnList = "idempotency_key", unique = true),
        @Index(name = "ix_txn_source_wallet", columnList = "source_wallet_id"),
        @Index(name = "ix_txn_dest_wallet", columnList = "destination_wallet_id")
})
public class WalletTransaction extends BaseEntity {

    @Column(name = "reference", nullable = false, length = 40, updatable = false)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20, updatable = false)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TransactionStatus status;

    @Column(name = "source_wallet_id")
    private UUID sourceWalletId;

    @Column(name = "destination_wallet_id")
    private UUID destinationWalletId;

    @Column(name = "amount_minor", nullable = false, updatable = false)
    private long amountMinor;

    @Column(name = "currency", nullable = false, length = 3, updatable = false)
    private String currency;

    @Column(name = "idempotency_key", nullable = false, length = 80, updatable = false)
    private String idempotencyKey;

    @Column(name = "description", length = 255)
    private String description;
}
