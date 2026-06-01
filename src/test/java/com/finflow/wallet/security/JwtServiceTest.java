package com.finflow.wallet.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        // 256-bit Base64 key for tests only.
        JwtProperties props = new JwtProperties(
                "dGVzdC1zZWNyZXQta2V5LXRoYXQtaXMtMzItYnl0ZXMtbG9uZyEh",
                15, 7, "finflow-test");
        jwtService = new JwtService(props);
    }

    @Test
    void accessTokenRoundTrips() {
        String subject = UUID.randomUUID().toString();
        String token = jwtService.generateAccessToken(subject, "USER");

        Optional<Claims> claims = jwtService.parse(token);
        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo(subject);
        assertThat(jwtService.isAccessToken(claims.get())).isTrue();
        assertThat(jwtService.isRefreshToken(claims.get())).isFalse();
    }

    @Test
    void refreshTokenIsTypedSeparately() {
        String token = jwtService.generateRefreshToken("subject");
        Claims claims = jwtService.parse(token).orElseThrow();
        assertThat(jwtService.isRefreshToken(claims)).isTrue();
        assertThat(jwtService.isAccessToken(claims)).isFalse();
    }

    @Test
    void tamperedTokenIsRejected() {
        String token = jwtService.generateAccessToken("subject", "USER");
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThat(jwtService.parse(tampered)).isEmpty();
    }

    @Test
    void garbageTokenIsRejected() {
        assertThat(jwtService.parse("not-a-jwt")).isEmpty();
    }
}
