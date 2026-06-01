package com.finflow.wallet.payment;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Withdrawal request debiting the caller's wallet to an external destination. */
public record WithdrawRequest(

        @NotNull
        @DecimalMin(value = "0.01", message = "amount must be positive")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @Size(max = 255)
        String description
) {
}
