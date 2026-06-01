package com.finflow.wallet.payment;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Peer-to-peer transfer from the caller's wallet to a recipient identified by email. */
public record TransferRequest(

        @NotBlank @Email
        String recipientEmail,

        @NotNull
        @DecimalMin(value = "0.01", message = "amount must be positive")
        @Digits(integer = 16, fraction = 2)
        BigDecimal amount,

        @Size(max = 255)
        String description
) {
}
