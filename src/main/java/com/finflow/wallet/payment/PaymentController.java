package com.finflow.wallet.payment;

import com.finflow.wallet.security.SecurityUtils;
import com.finflow.wallet.transaction.TransactionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Money-movement endpoints. Every call requires an {@code Idempotency-Key}
 * header so client retries (e.g. on network timeout) never double-charge.
 */
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Payments", description = "Deposit, withdraw and peer-to-peer transfer")
public class PaymentController {

    private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";

    private final PaymentService paymentService;

    @PostMapping("/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Top up the caller's wallet")
    public TransactionResponse deposit(
            @Parameter(description = "Unique key making the request idempotent", required = true)
            @RequestHeader(IDEMPOTENCY_HEADER) String idempotencyKey,
            @Valid @RequestBody DepositRequest request) {
        return paymentService.deposit(SecurityUtils.currentUserId(), request, idempotencyKey);
    }

    @PostMapping("/withdraw")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Withdraw from the caller's wallet")
    public TransactionResponse withdraw(
            @RequestHeader(IDEMPOTENCY_HEADER) String idempotencyKey,
            @Valid @RequestBody WithdrawRequest request) {
        return paymentService.withdraw(SecurityUtils.currentUserId(), request, idempotencyKey);
    }

    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Transfer funds to another user by email")
    public TransactionResponse transfer(
            @RequestHeader(IDEMPOTENCY_HEADER) String idempotencyKey,
            @Valid @RequestBody TransferRequest request) {
        return paymentService.transfer(SecurityUtils.currentUserId(), request, idempotencyKey);
    }
}
