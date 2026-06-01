package com.finflow.wallet.transaction;

import com.finflow.wallet.common.web.PageResponse;
import com.finflow.wallet.wallet.Wallet;
import com.finflow.wallet.wallet.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final TransactionMapper transactionMapper;
    private final WalletService walletService;

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> listForUser(UUID userId, Pageable pageable) {
        Wallet wallet = walletService.getByUserId(userId);
        return PageResponse.from(
                transactionRepository.findByWallet(wallet.getId(), pageable),
                transactionMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getById(UUID id) {
        return transactionRepository.findById(id)
                .map(transactionMapper::toResponse)
                .orElseThrow(() -> com.finflow.wallet.common.error.ApiException.of(
                        com.finflow.wallet.common.error.ErrorCode.TRANSACTION_NOT_FOUND));
    }
}
