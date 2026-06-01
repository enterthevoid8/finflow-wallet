package com.finflow.wallet.user;

import java.time.Instant;
import java.util.UUID;

/** Public projection of a user. */
public record UserResponse(
        UUID id,
        String email,
        String phone,
        String fullName,
        Role role,
        KycStatus kycStatus,
        boolean enabled,
        Instant createdAt
) {
}
