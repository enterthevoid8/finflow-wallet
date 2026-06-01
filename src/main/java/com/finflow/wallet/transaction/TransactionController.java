package com.finflow.wallet.transaction;

import com.finflow.wallet.common.web.PageResponse;
import com.finflow.wallet.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Transactions", description = "Transaction history")
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "List the caller's transactions, most recent first")
    public PageResponse<TransactionResponse> list(
            @PageableDefault(size = 20) Pageable pageable) {
        return transactionService.listForUser(SecurityUtils.currentUserId(), pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch a single transaction by id")
    public TransactionResponse get(@PathVariable UUID id) {
        return transactionService.getById(id);
    }
}
