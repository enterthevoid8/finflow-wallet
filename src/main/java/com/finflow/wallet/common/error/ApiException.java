package com.finflow.wallet.common.error;

import lombok.Getter;

/**
 * Base type for all domain-level failures. Carries a typed {@link ErrorCode}
 * so the web layer can render a consistent, status-correct response.
 */
@Getter
public class ApiException extends RuntimeException {

    private final transient ErrorCode errorCode;

    public ApiException(ErrorCode errorCode) {
        super(errorCode.defaultMessage());
        this.errorCode = errorCode;
    }

    public ApiException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public static ApiException of(ErrorCode code) {
        return new ApiException(code);
    }

    public static ApiException of(ErrorCode code, String message) {
        return new ApiException(code, message);
    }
}
