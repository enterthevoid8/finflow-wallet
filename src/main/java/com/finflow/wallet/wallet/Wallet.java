package com.finflow.wallet.wallet;

import com.finflow.wallet.common.BaseEntity;
import com.finflow.wallet.common.error.ApiException;
import com.finflow.wallet.common.error.ErrorCode;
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

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "wallets", indexes = {
        @Index(name = "ix_wallets_user_id", columnList = "user_id", unique = true)
})
public class Wallet extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    /** Balance held as integer minor units (e.g. paise) to avoid rounding drift. */
    @Column(name = "balance_minor", nullable = false)
    private long balanceMinor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private WalletStatus status;

    public boolean isActive() {
        return status == WalletStatus.ACTIVE;
    }

    /** Credit funds into this wallet. */
    public void credit(long amountMinor) {
        requirePositive(amountMinor);
        this.balanceMinor += amountMinor;
    }

    /** Debit funds, enforcing sufficient balance. */
    public void debit(long amountMinor) {
        requirePositive(amountMinor);
        if (this.balanceMinor < amountMinor) {
            throw ApiException.of(ErrorCode.INSUFFICIENT_FUNDS);
        }
        this.balanceMinor -= amountMinor;
    }

    private static void requirePositive(long amountMinor) {
        if (amountMinor <= 0) {
            throw ApiException.of(ErrorCode.VALIDATION_FAILED, "Amount must be positive");
        }
    }
}
