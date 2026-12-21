package com.banking.account.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountMovementIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void accountMovementLifecyclePersistsBalancesEnforcesIdempotencyAndGeneratesReport() throws Exception {
        String accountNumber = "IT" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String createAccount = """
                {"accountNumber":"%s","accountType":"AHORROS","initialBalance":100.00,"customerId":1}
                """.formatted(accountNumber);

        HttpResult createdAccount = request("POST", "/cuentas", createAccount, Map.of());
        assertThat(createdAccount.status()).isEqualTo(HttpStatus.CREATED.value());
        assertThat(createdAccount.location()).isNotNull();
        Long accountId = idFrom(URI.create(createdAccount.location()));
        assertThat(createdAccount.body()).contains("\"accountNumber\":\"" + accountNumber + "\"");

        HttpResult duplicateAccount = request("POST", "/cuentas", createAccount, Map.of());
        assertThat(duplicateAccount.status()).isEqualTo(HttpStatus.CONFLICT.value());

        HttpResult deposit = request("POST", "/movimientos",
                "{\"accountNumber\":\"" + accountNumber + "\",\"amount\":200.00}", Map.of());
        assertThat(deposit.status()).isEqualTo(HttpStatus.CREATED.value());
        Long depositId = idFrom(URI.create(deposit.location()));
        assertThat(currentBalance(accountId)).isEqualByComparingTo("300.00");
        assertThat(movementCount(accountId)).isEqualTo(1);

        HttpResult withdrawal = request("POST", "/movimientos",
                "{\"accountNumber\":\"" + accountNumber + "\",\"amount\":-50.00}", Map.of());
        assertThat(withdrawal.status()).isEqualTo(HttpStatus.CREATED.value());
        assertThat(currentBalance(accountId)).isEqualByComparingTo("250.00");

        Map<String, String> idempotencyHeaders = Map.of(
                "Content-Type", "application/json",
                "Idempotency-Key", "integration-" + UUID.randomUUID());
        String idempotentRequest = "{\"accountNumber\":\"" + accountNumber + "\",\"amount\":-10.00}";
        HttpResult firstReplay = request("POST", "/movimientos", idempotentRequest, idempotencyHeaders);
        HttpResult secondReplay = request("POST", "/movimientos", idempotentRequest, idempotencyHeaders);
        assertThat(firstReplay.status()).isEqualTo(HttpStatus.CREATED.value());
        assertThat(secondReplay.status()).isEqualTo(HttpStatus.CREATED.value());
        assertThat(secondReplay.body()).isEqualTo(firstReplay.body());
        assertThat(secondReplay.location()).isEqualTo(firstReplay.location());
        assertThat(currentBalance(accountId)).isEqualByComparingTo("240.00");
        assertThat(movementCount(accountId)).isEqualTo(3);

        HttpResult insufficientWithdrawal = request("POST", "/movimientos",
                "{\"accountNumber\":\"" + accountNumber + "\",\"amount\":-1000.00}", Map.of());
        assertThat(insufficientWithdrawal.status()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY.value());
        assertThat(insufficientWithdrawal.body()).contains("\"detail\":\"Saldo no disponible\"");
        assertThat(currentBalance(accountId)).isEqualByComparingTo("240.00");

        Long latestMovementId = idFrom(URI.create(firstReplay.location()));
        HttpResult correctedLatest = request(
                "PATCH", "/movimientos/" + latestMovementId, "{\"amount\":-20.00}", Map.of());
        assertThat(correctedLatest.status()).isEqualTo(HttpStatus.OK.value());
        assertThat(currentBalance(accountId)).isEqualByComparingTo("230.00");

        HttpResult rejectedHistoricalEdit = request(
                "PUT", "/movimientos/" + depositId, "{\"amount\":210.00}", Map.of());
        assertThat(rejectedHistoricalEdit.status())
                .isIn(HttpStatus.CONFLICT.value(), HttpStatus.UNPROCESSABLE_ENTITY.value());
        assertThat(currentBalance(accountId)).isEqualByComparingTo("230.00");

        LocalDate today = LocalDate.now(Clock.systemUTC());
        HttpResult report = request("GET", "/reportes?fecha=" + today + "," + today + "&cliente=1", null, Map.of());
        assertThat(report.status()).isEqualTo(HttpStatus.OK.value());
        assertThat(report.body())
                .contains("\"customerId\":1")
                .contains(accountNumber)
                .contains("\"movementAmount\":-20.00");

        assertThat(request("GET", "/reportes?fecha=2026-02-01,2026-01-01&cliente=1", null, Map.of()).status())
                .isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(request("DELETE", "/cuentas/" + accountId, null, Map.of()).status())
                .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED.value());
        assertThat(request("DELETE", "/movimientos/" + latestMovementId, null, Map.of()).status())
                .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED.value());
    }

    private HttpResult request(String method, String path, String body, Map<String, String> headers)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
        headers.forEach(builder::header);
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body);
        if (body != null) {
            builder.header("Content-Type", "application/json");
        }
        HttpResponse<String> response = httpClient.send(
                builder.method(method, publisher).build(), HttpResponse.BodyHandlers.ofString());
        return new HttpResult(
                response.statusCode(),
                response.headers().firstValue("Location").orElse(null),
                response.body());
    }

    private BigDecimal currentBalance(Long accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT current_balance FROM account_schema.account WHERE id = ?",
                BigDecimal.class, accountId);
    }

    private int movementCount(Long accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM account_schema.movement WHERE account_id = ?",
                Integer.class, accountId);
    }

    private Long idFrom(URI location) {
        return Long.valueOf(location.getPath().substring(location.getPath().lastIndexOf('/') + 1));
    }

    private record HttpResult(int status, String location, String body) {
    }
}
