package com.finflow.wallet.wallet;

import com.finflow.wallet.common.error.ApiException;
import com.finflow.wallet.common.error.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WalletTest {

    private Wallet activeWallet(long balanceMinor) {
        return Wallet.builder()
                .currency("INR")
                .balanceMinor(balanceMinor)
                .status(WalletStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("credit increases the balance")
    void creditIncreasesBalance() {
        Wallet wallet = activeWallet(1_000);
        wallet.credit(500);
        assertThat(wallet.getBalanceMinor()).isEqualTo(1_500);
    }

    @Test
    @DisplayName("debit decreases the balance when funds are sufficient")
    void debitDecreasesBalance() {
        Wallet wallet = activeWallet(1_000);
        wallet.debit(400);
        assertThat(wallet.getBalanceMinor()).isEqualTo(600);
    }

    @Test
    @DisplayName("debit beyond balance throws INSUFFICIENT_FUNDS")
    void debitBeyondBalanceFails() {
        Wallet wallet = activeWallet(100);
        assertThatThrownBy(() -> wallet.debit(101))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INSUFFICIENT_FUNDS);
        assertThat(wallet.getBalanceMinor()).isEqualTo(100);
    }

    @Test
    @DisplayName("non-positive amounts are rejected")
    void nonPositiveAmountsRejected() {
        Wallet wallet = activeWallet(1_000);
        assertThatThrownBy(() -> wallet.credit(0)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> wallet.debit(-5)).isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("isActive reflects status")
    void isActiveReflectsStatus() {
        assertThat(activeWallet(0).isActive()).isTrue();
        Wallet frozen = activeWallet(0);
        frozen.setStatus(WalletStatus.FROZEN);
        assertThat(frozen.isActive()).isFalse();
    }
}
