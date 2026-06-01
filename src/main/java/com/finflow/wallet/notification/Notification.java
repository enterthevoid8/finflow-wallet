package com.finflow.wallet.notification;

import com.finflow.wallet.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/** A user-facing notification generated from a transaction event. */
@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "notifications", indexes = {
        @Index(name = "ix_notifications_wallet", columnList = "wallet_id"),
        @Index(name = "ix_notifications_txn", columnList = "transaction_id", unique = true)
})
public class Notification extends BaseEntity {

    @Column(name = "wallet_id")
    private UUID walletId;

    @Column(name = "transaction_id", nullable = false, updatable = false)
    private UUID transactionId;

    @Column(name = "message", nullable = false, length = 500)
    private String message;

    @Column(name = "read_flag", nullable = false)
    private boolean read;
}
