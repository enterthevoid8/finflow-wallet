package com.finflow.wallet.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalised JWT settings.
 *
 * @param secret           Base64-encoded HMAC signing key (min 256 bits).
 * @param accessTtlMinutes Access-token lifetime in minutes.
 * @param refreshTtlDays   Refresh-token lifetime in days.
 * @param issuer           Token issuer claim.
 */
@ConfigurationProperties(prefix = "finflow.security.jwt")
public record JwtProperties(
        String secret,
        long accessTtlMinutes,
        long refreshTtlDays,
        String issuer
) {
}
