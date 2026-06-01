package com.finflow.wallet.integration;

import com.finflow.wallet.ratelimit.RedisRateLimiter;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.KafkaTemplate;

/**
 * Replaces external infrastructure (Redis, Kafka) with lightweight stand-ins so
 * integration tests focus on the persistence + transaction logic. PostgreSQL is
 * still a real container (see {@link AbstractIntegrationTest}).
 */
@TestConfiguration
public class IntegrationTestConfig {

    /** In-memory cache manager instead of Redis. */
    @Bean
    @Primary
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("wallets");
    }

    /** Rate limiter that always allows, so tests are not throttled. */
    @Bean
    @Primary
    public RedisRateLimiter rateLimiter() {
        RedisRateLimiter mock = Mockito.mock(RedisRateLimiter.class);
        Mockito.when(mock.tryConsume(Mockito.anyString())).thenReturn(true);
        return mock;
    }

    /** No-op Kafka template so the outbox publisher can run without a broker. */
    @Bean
    @Primary
    @SuppressWarnings("unchecked")
    public KafkaTemplate<String, String> kafkaTemplate() {
        return Mockito.mock(KafkaTemplate.class);
    }
}
