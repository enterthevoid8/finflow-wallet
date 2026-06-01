package com.finflow.wallet.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Token-bucket rate-limit settings.
 *
 * @param enabled      Master on/off switch.
 * @param capacity     Maximum burst the bucket can hold.
 * @param refillTokens Tokens replenished each {@code refillPeriod}.
 * @param refillPeriod Replenishment interval.
 */
@ConfigurationProperties(prefix = "finflow.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        long capacity,
        long refillTokens,
        Duration refillPeriod
) {
}
