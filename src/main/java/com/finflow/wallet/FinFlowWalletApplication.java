package com.finflow.wallet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * FinFlow — a production-grade digital wallet &amp; payments platform.
 *
 * <p>Demonstrates a modern enterprise Java stack: Spring Boot 3, Spring Security
 * (JWT), JPA/Hibernate + Flyway on PostgreSQL, Redis caching + rate limiting,
 * Kafka event streaming via the transactional outbox pattern, Resilience4j,
 * Micrometer/Prometheus observability and OpenAPI documentation.
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableCaching
@EnableScheduling
public class FinFlowWalletApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinFlowWalletApplication.class, args);
    }
}
