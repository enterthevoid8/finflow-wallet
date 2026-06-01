package com.finflow.wallet.wallet;

/** Lifecycle states controlling whether a wallet may move money. */
public enum WalletStatus {
    ACTIVE,
    FROZEN,
    CLOSED
}
