package com.finflow.wallet.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finflow.wallet.outbox.OutboxEventRepository;
import com.finflow.wallet.outbox.OutboxStatus;
import com.finflow.wallet.payment.DepositRequest;
import com.finflow.wallet.payment.TransferRequest;
import com.finflow.wallet.user.LoginRequest;
import com.finflow.wallet.user.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@Import(IntegrationTestConfig.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PaymentFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired TestRestTemplate rest;
    @Autowired ObjectMapper objectMapper;
    @Autowired OutboxEventRepository outboxEventRepository;

    @Test
    void fullDepositAndTransferFlow() throws Exception {
        // Register two users (each auto-provisioned a wallet)
        register("alice@example.com", "9990000001", "Alice");
        register("bob@example.com", "9990000002", "Bob");

        String aliceToken = login("alice@example.com");

        // Alice deposits 100.00
        ResponseEntity<String> deposit = post("/api/v1/payments/deposit", aliceToken,
                objectMapper.writeValueAsString(new DepositRequest(new BigDecimal("100.00"), "salary")),
                "idem-deposit-1");
        assertThat(deposit.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Balance should reflect the deposit
        JsonNode wallet = objectMapper.readTree(get("/api/v1/wallet", aliceToken).getBody());
        assertThat(wallet.get("balanceMinor").asLong()).isEqualTo(10_000L);

        // Replaying the same deposit (same idempotency key) must NOT double-credit
        post("/api/v1/payments/deposit", aliceToken,
                objectMapper.writeValueAsString(new DepositRequest(new BigDecimal("100.00"), "salary")),
                "idem-deposit-1");
        JsonNode walletAfterReplay = objectMapper.readTree(get("/api/v1/wallet", aliceToken).getBody());
        assertThat(walletAfterReplay.get("balanceMinor").asLong()).isEqualTo(10_000L);

        // Alice transfers 30.00 to Bob
        ResponseEntity<String> transfer = post("/api/v1/payments/transfer", aliceToken,
                objectMapper.writeValueAsString(
                        new TransferRequest("bob@example.com", new BigDecimal("30.00"), "lunch")),
                "idem-transfer-1");
        assertThat(transfer.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Alice down to 70.00, Bob up to 30.00
        JsonNode aliceWallet = objectMapper.readTree(get("/api/v1/wallet", aliceToken).getBody());
        assertThat(aliceWallet.get("balanceMinor").asLong()).isEqualTo(7_000L);

        String bobToken = login("bob@example.com");
        JsonNode bobWallet = objectMapper.readTree(get("/api/v1/wallet", bobToken).getBody());
        assertThat(bobWallet.get("balanceMinor").asLong()).isEqualTo(3_000L);

        // Outbox should contain the staged events (deposit + transfer)
        assertThat(outboxEventRepository.findBatchForPublishing(OutboxStatus.PENDING, PageRequest.of(0, 50)))
                .hasSizeGreaterThanOrEqualTo(2);
    }

    @Test
    void insufficientFundsIsRejected() throws Exception {
        register("charlie@example.com", "9990000003", "Charlie");
        String token = login("charlie@example.com");

        ResponseEntity<String> withdraw = post("/api/v1/payments/withdraw", token,
                objectMapper.writeValueAsString(
                        new com.finflow.wallet.payment.WithdrawRequest(new BigDecimal("10.00"), null)),
                "idem-w-1");

        assertThat(withdraw.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        JsonNode problem = objectMapper.readTree(withdraw.getBody());
        assertThat(problem.get("code").asText()).isEqualTo("INSUFFICIENT_FUNDS");
    }

    @Test
    void protectedEndpointRequiresAuth() {
        ResponseEntity<String> response = rest.getForEntity("/api/v1/wallet", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // ----- helpers -----

    private void register(String email, String phone, String name) throws Exception {
        String body = objectMapper.writeValueAsString(
                new RegisterRequest(email, phone, "password123", name));
        ResponseEntity<String> response = rest.postForEntity(
                "/api/v1/auth/register", jsonEntity(body, null), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    private String login(String email) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginRequest(email, "password123"));
        ResponseEntity<String> response = rest.postForEntity(
                "/api/v1/auth/login", jsonEntity(body, null), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return objectMapper.readTree(response.getBody()).get("accessToken").asText();
    }

    private ResponseEntity<String> post(String path, String token, String body, String idempotencyKey) {
        HttpHeaders headers = jsonHeaders(token);
        if (idempotencyKey != null) {
            headers.add("Idempotency-Key", idempotencyKey);
        }
        return rest.exchange(path, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
    }

    private ResponseEntity<String> get(String path, String token) {
        return rest.exchange(path, HttpMethod.GET, new HttpEntity<>(jsonHeaders(token)), String.class);
    }

    private HttpEntity<String> jsonEntity(String body, String token) {
        return new HttpEntity<>(body, jsonHeaders(token));
    }

    private HttpHeaders jsonHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return headers;
    }
}
