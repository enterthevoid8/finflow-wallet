package com.finflow.wallet.wallet;

import com.finflow.wallet.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wallet")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Wallet", description = "Wallet balance operations")
public class WalletController {

    private final WalletService walletService;

    @GetMapping
    @Operation(summary = "Fetch the authenticated user's wallet and balance")
    public WalletResponse myWallet() {
        return walletService.getBalanceForUser(SecurityUtils.currentUserId());
    }
}
