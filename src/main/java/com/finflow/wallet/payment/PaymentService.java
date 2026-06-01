package com.finflow.wallet.payment;

import com.finflow.wallet.common.MoneyUtil;
import com.finflow.wallet.common.error.ApiException;
import com.finflow.wallet.common.error.ErrorCode;
import com.finflow.wallet.outbox.OutboxService;
import com.finflow.wallet.transaction.LedgerDirection;
import com.finflow.wallet.transaction.LedgerEntry;
import com.finflow.wallet.transaction.LedgerEntryRepository;
import com.finflow.wallet.transaction.TransactionEvent;
import com.finflow.wallet.transaction.TransactionMapper;
import com.finflow.wallet.transaction.TransactionRepository;
import com.finflow.wallet.transaction.TransactionResponse;
import com.finflow.wallet.transaction.TransactionStatus;
import com.finflow.wallet.transaction.TransactionType;
import com.finflow.wallet.transaction.WalletTransaction;
import com.finflow.wallet.user.User;
import com.finflow.wallet.user.UserRepository;
import com.finflow.wallet.wallet.Wallet;
import com.finflow.wallet.wallet.WalletRepository;
import com.finflow.wallet.wallet.WalletService;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Transactional orchestration for all money movement. Every operation is:
 * <ul>
 *   <li><b>idempotent</b> — keyed by a client-supplied Idempotency-Key;</li>
 *   <li><b>concurrency-safe</b> — wallets are loaded under a pessimistic write
 *       lock in a deterministic order to avoid deadlocks;</li>
 *   <li><b>auditable</b> — each movement writes balanced double-entry ledger rows;</li>
 *   <li><b>reliably evented</b> — a {@code TransactionEvent} is staged in the
 *       outbox within the same transaction.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final String AGGREGATE_TYPE = "WalletTransaction";
    private static final String EVENT_TYPE = "transaction.completed";

    private final WalletRepository walletRepository;
    private final WalletService walletService;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final OutboxService outboxService;
    private final TransactionMapper transactionMapper;
    private final MeterRegistry meterRegistry;

    @Transactional
    public TransactionResponse deposit(UUID userId, DepositRequest request, String idempotencyKey) {
        return replayOrExecute(idempotencyKey, () -> {
            long amount = MoneyUtil.toMinor(request.amount());
            Wallet wallet = lockSingle(walletService.getByUserId(userId).getId());
            requireActive(wallet);

            wallet.credit(amount);
            walletRepository.save(wallet);

            WalletTransaction txn = newTransaction(TransactionType.DEPOSIT, null, wallet.getId(),
                    amount, wallet.getCurrency(), idempotencyKey, request.description());
            persist(txn);
            writeLedger(txn.getId(), wallet.getId(), LedgerDirection.CREDIT, amount, wallet.getBalanceMinor());

            finalise(txn, userId, null);
            return txn;
        });
    }

    @Transactional
    public TransactionResponse withdraw(UUID userId, WithdrawRequest request, String idempotencyKey) {
        return replayOrExecute(idempotencyKey, () -> {
            long amount = MoneyUtil.toMinor(request.amount());
            Wallet wallet = lockSingle(walletService.getByUserId(userId).getId());
            requireActive(wallet);

            wallet.debit(amount);
            walletRepository.save(wallet);

            WalletTransaction txn = newTransaction(TransactionType.WITHDRAWAL, wallet.getId(), null,
                    amount, wallet.getCurrency(), idempotencyKey, request.description());
            persist(txn);
            writeLedger(txn.getId(), wallet.getId(), LedgerDirection.DEBIT, amount, wallet.getBalanceMinor());

            finalise(txn, userId, null);
            return txn;
        });
    }

    @Transactional
    public TransactionResponse transfer(UUID userId, TransferRequest request, String idempotencyKey) {
        return replayOrExecute(idempotencyKey, () -> {
            long amount = MoneyUtil.toMinor(request.amount());

            Wallet sourceRef = walletService.getByUserId(userId);
            User recipient = userRepository.findByEmail(request.recipientEmail().toLowerCase())
                    .orElseThrow(() -> ApiException.of(ErrorCode.USER_NOT_FOUND, "Recipient not found"));
            Wallet destRef = walletService.getByUserId(recipient.getId());

            if (sourceRef.getId().equals(destRef.getId())) {
                throw ApiException.of(ErrorCode.SELF_TRANSFER_NOT_ALLOWED);
            }
            if (!sourceRef.getCurrency().equals(destRef.getCurrency())) {
                throw ApiException.of(ErrorCode.CURRENCY_MISMATCH);
            }

            Map<UUID, Wallet> locked = lockMany(List.of(sourceRef.getId(), destRef.getId()));
            Wallet source = locked.get(sourceRef.getId());
            Wallet dest = locked.get(destRef.getId());
            requireActive(source);
            requireActive(dest);

            source.debit(amount);
            dest.credit(amount);
            walletRepository.save(source);
            walletRepository.save(dest);

            WalletTransaction txn = newTransaction(TransactionType.TRANSFER, source.getId(), dest.getId(),
                    amount, source.getCurrency(), idempotencyKey, request.description());
            persist(txn);
            writeLedger(txn.getId(), source.getId(), LedgerDirection.DEBIT, amount, source.getBalanceMinor());
            writeLedger(txn.getId(), dest.getId(), LedgerDirection.CREDIT, amount, dest.getBalanceMinor());

            finalise(txn, userId, recipient.getId());
            return txn;
        });
    }

    // ---------------------------------------------------------------------
    // Internal helpers
    // ---------------------------------------------------------------------

    private TransactionResponse replayOrExecute(String idempotencyKey,
                                                java.util.function.Supplier<WalletTransaction> action) {
        Optional<WalletTransaction> existing = transactionRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            log.info("Idempotent replay for key {}", idempotencyKey);
            return transactionMapper.toResponse(existing.get());
        }
        try {
            WalletTransaction txn = action.get();
            return transactionMapper.toResponse(txn);
        } catch (DataIntegrityViolationException ex) {
            // A concurrent request with the same key won the unique-constraint race.
            log.warn("Idempotency-key conflict for {}", idempotencyKey);
            throw ApiException.of(ErrorCode.IDEMPOTENCY_CONFLICT);
        }
    }

    private Wallet lockSingle(UUID walletId) {
        return walletRepository.findForUpdate(List.of(walletId)).stream()
                .findFirst()
                .orElseThrow(() -> ApiException.of(ErrorCode.WALLET_NOT_FOUND));
    }

    private Map<UUID, Wallet> lockMany(List<UUID> walletIds) {
        return walletRepository.findForUpdate(walletIds.stream().sorted().toList()).stream()
                .collect(Collectors.toMap(Wallet::getId, Function.identity()));
    }

    private static void requireActive(Wallet wallet) {
        if (!wallet.isActive()) {
            throw ApiException.of(ErrorCode.WALLET_INACTIVE);
        }
    }

    private WalletTransaction newTransaction(TransactionType type, UUID sourceWalletId,
                                             UUID destinationWalletId, long amountMinor,
                                             String currency, String idempotencyKey, String description) {
        return WalletTransaction.builder()
                .reference(generateReference())
                .type(type)
                .status(TransactionStatus.COMPLETED)
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amountMinor(amountMinor)
                .currency(currency)
                .idempotencyKey(idempotencyKey)
                .description(description)
                .build();
    }

    private void persist(WalletTransaction txn) {
        transactionRepository.saveAndFlush(txn);
    }

    private void writeLedger(UUID transactionId, UUID walletId, LedgerDirection direction,
                             long amountMinor, long balanceAfterMinor) {
        ledgerEntryRepository.save(LedgerEntry.builder()
                .transactionId(transactionId)
                .walletId(walletId)
                .direction(direction)
                .amountMinor(amountMinor)
                .balanceAfterMinor(balanceAfterMinor)
                .build());
    }

    /** Stages the outbox event, evicts balance caches and records metrics. */
    private void finalise(WalletTransaction txn, UUID payerUserId, UUID payeeUserId) {
        TransactionEvent event = new TransactionEvent(
                txn.getId(), txn.getReference(), txn.getType(), txn.getStatus(),
                txn.getSourceWalletId(), txn.getDestinationWalletId(),
                txn.getAmountMinor(), txn.getCurrency(), Instant.now());
        outboxService.record(AGGREGATE_TYPE, txn.getId(), EVENT_TYPE, event);

        walletService.evictUserCache(payerUserId);
        if (payeeUserId != null) {
            walletService.evictUserCache(payeeUserId);
        }

        meterRegistry.counter("finflow.transactions",
                "type", txn.getType().name(),
                "status", txn.getStatus().name()).increment();
        log.info("{} {} completed: {} {} (ref {})",
                txn.getType(), txn.getId(), MoneyUtil.toMajor(txn.getAmountMinor()),
                txn.getCurrency(), txn.getReference());
    }

    private static String generateReference() {
        return "TXN-" + Long.toString(System.currentTimeMillis(), 36).toUpperCase()
                + "-" + Integer.toString(ThreadLocalRandom.current().nextInt(0x10000, 0x100000), 36).toUpperCase();
    }
}
