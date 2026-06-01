package com.finflow.wallet.ratelimit;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Distributed token-bucket limiter backed by Redis. The bucket maths runs
 * inside a single Lua script so the read-modify-write cycle is atomic across
 * application instances.
 */
@Slf4j
@Component
public class RedisRateLimiter {

    private final StringRedisTemplate redisTemplate;
    private final RedisScript<Long> tokenBucketScript;
    private final RateLimitProperties properties;

    public RedisRateLimiter(StringRedisTemplate redisTemplate, RateLimitProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptSource(new ResourceScriptSource(new ClassPathResource("scripts/token_bucket.lua")));
        script.setResultType(Long.class);
        this.tokenBucketScript = script;
    }

    /**
     * @return {@code true} if the caller identified by {@code key} may proceed.
     */
    public boolean tryConsume(String key) {
        if (!properties.enabled()) {
            return true;
        }
        try {
            Long allowed = redisTemplate.execute(
                    tokenBucketScript,
                    List.of("rate-limit:" + key),
                    Long.toString(properties.capacity()),
                    Long.toString(properties.refillTokens()),
                    Long.toString(properties.refillPeriod().toMillis()),
                    Long.toString(System.currentTimeMillis()),
                    "1");
            return allowed != null && allowed == 1L;
        } catch (RuntimeException ex) {
            // Fail-open: never let a limiter outage take down the API.
            log.warn("Rate limiter unavailable, allowing request: {}", ex.getMessage());
            return true;
        }
    }
}
