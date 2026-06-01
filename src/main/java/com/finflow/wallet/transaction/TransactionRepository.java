package com.finflow.wallet.transaction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<WalletTransaction, UUID> {

    Optional<WalletTransaction> findByIdempotencyKey(String idempotencyKey);

    @Query("""
            select t from WalletTransaction t
            where t.sourceWalletId = :walletId or t.destinationWalletId = :walletId
            order by t.createdAt desc
            """)
    Page<WalletTransaction> findByWallet(@Param("walletId") UUID walletId, Pageable pageable);
}
