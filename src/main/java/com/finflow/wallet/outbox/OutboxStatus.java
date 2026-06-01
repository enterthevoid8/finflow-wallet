package com.finflow.wallet.outbox;

/** Delivery state of an outbox record. */
public enum OutboxStatus {
    PENDING,
    PUBLISHED,
    FAILED
}
