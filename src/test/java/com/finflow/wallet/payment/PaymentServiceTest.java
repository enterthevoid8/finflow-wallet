package com.finflow.wallet.payment;

import com.finflow.wallet.common.error.ApiException;
import com.finflow.wallet.common.error.ErrorCode;
import com.finflow.wallet.outbox.OutboxService;
import com.finflow.wallet.transaction.LedgerEntryRepository;
import com.finflow.wallet.transaction.TransactionMapper;
import com.finflow.wallet.transaction.TransactionRepository;
import com.finflow.wallet.transaction.TransactionResponse;
import com.finflow.wallet.transaction.TransactionType;
import com.finflow.wallet.transaction.WalletTransaction;
import com.finflow.wallet.user.User;
import com.finflow.wallet.user.UserRepository;
import com.finflow.wallet.wallet.Wallet;
import com.finflow.wallet.wallet.WalletRepository;
import com.finflow.wallet.wallet.WalletService;
import com.finflow.wallet.wallet.WalletStatus;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PaymentServiceTest {

    @Mock WalletRepository walletRepository;
    @Mock WalletService walletService;
    @Mock UserRepository userRepository;
    @Mock TransactionRepository transactionRepository;
    @Mock LedgerEntryRepository ledgerEntryRepository;
    @Mock OutboxService outboxService;
    @Mock TransactionMapper transactionMapper;
    @Spy SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();

    @InjectMocks PaymentService paymentService;

    private UUID userId;
    private Wallet wallet;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        wallet = Wallet.builder()
                .userId(userId).currency("INR").balanceMinor(10_000).status(WalletStatus.ACTIVE)
                .build();
        when(transactionMapper.toResponse(any())).thenAnswer(inv -> {
            WalletTransaction t = inv.getArgument(0);
            return new TransactionResponse(t.getId(), t.getReference(), t.getType(), t.getStatus(),
                    t.getSourceWalletId(), t.getDestinationWalletId(),
                    BigDecimal.ZERO, t.getAmountMinor(), t.getCurrency(), t.getDescription(), null);
        });
    }

    @Test
    @DisplayName("deposit credits wallet and records an outbox event")
    void depositCreditsWallet() {
        when(transactionRepository.findByIdempotencyKey("k1")).thenReturn(Optional.empty());
        when(walletService.getByUserId(userId)).thenReturn(wallet);
        when(walletRepository.findForUpdate(List.of(wallet.getId()))).thenReturn(List.of(wallet));

        TransactionResponse response = paymentService.deposit(
                userId, new DepositRequest(new BigDecimal("50.00"), "top up"), "k1");

        assertThat(wallet.getBalanceMinor()).isEqualTo(15_000);
        assertThat(response.type()).isEqualTo(TransactionType.DEPOSIT);
        verify(outboxService).record(eq("WalletTransaction"), any(), eq("transaction.completed"), any());
        verify(walletService).evictUserCache(userId);
    }

    @Test
    @DisplayName("withdraw beyond balance fails and does not emit an event")
    void withdrawInsufficientFunds() {
        when(transactionRepository.findByIdempotencyKey("k2")).thenReturn(Optional.empty());
        when(walletService.getByUserId(userId)).thenReturn(wallet);
        when(walletRepository.findForUpdate(List.of(wallet.getId()))).thenReturn(List.of(wallet));

        assertThatThrownBy(() -> paymentService.withdraw(
                userId, new WithdrawRequest(new BigDecimal("500.00"), null), "k2"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INSUFFICIENT_FUNDS);

        verify(outboxService, never()).record(any(), any(), any(), any());
    }

    @Test
    @DisplayName("idempotent replay returns the existing transaction without re-charging")
    void idempotentReplay() {
        WalletTransaction existing = WalletTransaction.builder()
                .reference("TXN-EXISTING").type(TransactionType.DEPOSIT).amountMinor(5_000)
                .currency("INR").idempotencyKey("dup").build();
        when(transactionRepository.findByIdempotencyKey("dup")).thenReturn(Optional.of(existing));

        paymentService.deposit(userId, new DepositRequest(new BigDecimal("50.00"), null), "dup");

        verify(walletRepository, never()).findForUpdate(anyList());
        verify(outboxService, never()).record(any(), any(), any(), any());
    }

    @Test
    @DisplayName("transfer moves funds between two wallets")
    void transferMovesFunds() {
        UUID recipientId = UUID.randomUUID();
        Wallet destination = Wallet.builder()
                .userId(recipientId).currency("INR").balanceMinor(0).status(WalletStatus.ACTIVE)
                .build();
        User recipient = User.builder().email("bob@example.com").build();
        recipient.setId(recipientId);

        when(transactionRepository.findByIdempotencyKey("t1")).thenReturn(Optional.empty());
        when(walletService.getByUserId(userId)).thenReturn(wallet);
        when(walletService.getByUserId(recipientId)).thenReturn(destination);
        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(recipient));
        when(walletRepository.findForUpdate(anyList())).thenReturn(List.of(wallet, destination));

        paymentService.transfer(userId,
                new TransferRequest("bob@example.com", new BigDecimal("30.00"), "lunch"), "t1");

        assertThat(wallet.getBalanceMinor()).isEqualTo(7_000);
        assertThat(destination.getBalanceMinor()).isEqualTo(3_000);
        verify(outboxService).record(eq("WalletTransaction"), any(), eq("transaction.completed"), any());
    }

    @Test
    @DisplayName("self-transfer is rejected")
    void selfTransferRejected() {
        User self = User.builder().email("me@example.com").build();
        self.setId(userId);
        when(transactionRepository.findByIdempotencyKey("t2")).thenReturn(Optional.empty());
        when(walletService.getByUserId(userId)).thenReturn(wallet);
        when(userRepository.findByEmail("me@example.com")).thenReturn(Optional.of(self));

        assertThatThrownBy(() -> paymentService.transfer(userId,
                new TransferRequest("me@example.com", new BigDecimal("10.00"), null), "t2"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getErrorCode())
                .isEqualTo(ErrorCode.SELF_TRANSFER_NOT_ALLOWED);
    }
}
