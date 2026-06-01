package com.finflow.wallet.config;

import com.finflow.wallet.ratelimit.RateLimitProperties;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;

import java.time.Duration;

import static com.finflow.wallet.wallet.WalletService.WALLET_CACHE;

@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
public class CacheConfig {

    /** Applies a short TTL to the wallet-balance cache so stale reads self-heal. */
    @Bean
    public RedisCacheManagerBuilderCustomizer cacheManagerCustomizer() {
        return builder -> builder.withCacheConfiguration(
                WALLET_CACHE,
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(Duration.ofSeconds(60))
                        .disableCachingNullValues());
    }
}
