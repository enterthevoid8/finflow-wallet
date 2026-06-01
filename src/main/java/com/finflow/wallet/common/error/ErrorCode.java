package com.finflow.wallet.common.error;

import org.springframework.http.HttpStatus;

/**
 * Stable, machine-readable error catalogue. Codes are part of the public API
 * contract and surfaced in every error response body.
 */
public enum ErrorCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Request validation failed"),
    AUTHENTICATION_FAILED(HttpStatus.UNAUTHORIZED, "Authentication failed"),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "Access denied"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "User not found"),
    WALLET_NOT_FOUND(HttpStatus.NOT_FOUND, "Wallet not found"),
    TRANSACTION_NOT_FOUND(HttpStatus.NOT_FOUND, "Transaction not found"),
    EMAIL_ALREADY_USED(HttpStatus.CONFLICT, "Email already registered"),
    PHONE_ALREADY_USED(HttpStatus.CONFLICT, "Phone already registered"),
    INSUFFICIENT_FUNDS(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient wallet balance"),
    WALLET_INACTIVE(HttpStatus.UNPROCESSABLE_ENTITY, "Wallet is not active"),
    SELF_TRANSFER_NOT_ALLOWED(HttpStatus.UNPROCESSABLE_ENTITY, "Cannot transfer to the same wallet"),
    CURRENCY_MISMATCH(HttpStatus.UNPROCESSABLE_ENTITY, "Source and destination currency differ"),
    IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "Idempotency key reused with a different request"),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT, "Concurrent modification detected, please retry"),
    RATE_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "Too many requests"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus status() {
        return status;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
