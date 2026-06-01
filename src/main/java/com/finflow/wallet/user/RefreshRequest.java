package com.finflow.wallet.user;

import jakarta.validation.constraints.NotBlank;

/** Refresh-token exchange payload. */
public record RefreshRequest(

        @NotBlank
        String refreshToken
) {
}
