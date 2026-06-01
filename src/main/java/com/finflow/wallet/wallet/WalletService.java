package com.finflow.wallet.wallet;

import com.finflow.wallet.common.error.ApiException;
import com.finflow.wallet.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WalletService {

    public static final String WALLET_CACHE = "wallets";

    private final WalletRepository walletRepository;
    private final WalletMapper walletMapper;

    /** Creates the single wallet a user is entitled to. */
    @Transactional
    public Wallet createForUser(UUID userId, String currency) {
        if (walletRepository.findByUserId(userId).isPresent()) {
            // Idempotent provisioning: a user already has a wallet.
            return walletRepository.findByUserId(userId).orElseThrow();
        }
        Wallet wallet = Wallet.builder()
                .userId(userId)
                .currency(currency)
                .balanceMinor(0L)
                .status(WalletStatus.ACTIVE)
                .build();
        return walletRepository.save(wallet);
    }

    @Transactional(readOnly = true)
    public Wallet getByUserId(UUID userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> ApiException.of(ErrorCode.WALLET_NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public Wallet getById(UUID walletId) {
        return walletRepository.findById(walletId)
                .orElseThrow(() -> ApiException.of(ErrorCode.WALLET_NOT_FOUND));
    }

    /**
     * Balance projection for the owning user. Cached by user id; the cache is
     * evicted whenever the balance changes (see {@link #evictUserCache}).
     */
    @Cacheable(cacheNames = WALLET_CACHE, key = "#userId")
    @Transactional(readOnly = true)
    public WalletResponse getBalanceForUser(UUID userId) {
        return walletMapper.toResponse(getByUserId(userId));
    }

    @CacheEvict(cacheNames = WALLET_CACHE, key = "#userId")
    public void evictUserCache(UUID userId) {
        log.debug("Evicted wallet cache for user {}", userId);
    }
}
