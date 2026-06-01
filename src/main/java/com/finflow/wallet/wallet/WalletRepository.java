package com.finflow.wallet.wallet;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    Optional<Wallet> findByUserId(UUID userId);

    /**
     * Loads wallets for update under a {@code PESSIMISTIC_WRITE} lock. Callers
     * must pass ids in a deterministic (sorted) order so concurrent transfers
     * acquire locks in the same sequence, preventing deadlocks.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from Wallet w where w.id in :ids order by w.id asc")
    List<Wallet> findForUpdate(@Param("ids") List<UUID> ids);
}
