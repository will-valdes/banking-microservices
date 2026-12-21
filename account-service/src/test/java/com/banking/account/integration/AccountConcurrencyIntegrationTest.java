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
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountConcurrencyIntegrationTest extends PostgresIntegrationTestBase {

    private static final Map<String, String> JSON_HEADERS = Map.of("Content-Type", "application/json");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void competingWithdrawalsAllowOnlyOneRequestAndPreserveNonNegativeBalance() throws Exception {
        Long accountId = createAccount("1000.00");

        List<HttpResult> responses = concurrently(2, () -> withdrawal(accountNumberFor(accountId), "800.00"));

        assertWithdrawalOutcomes(responses, 1, 1);
        assertThat(currentBalance(accountId)).isEqualByComparingTo("200.00");
        assertThat(movementCount(accountId)).isEqualTo(1);
        assertThat(minimumBalance(accountId)).isGreaterThanOrEqualTo(BigDecimal.ZERO);
    }

    @Test
    void fiveCompetingWithdrawalsAreSerializedAndPersistConsistentBalances() throws Exception {
        String accountNumber = uniqueAccountNumber();
        Long accountId = createAccount(accountNumber, "500.00");

        List<HttpResult> responses = concurrently(5, () -> withdrawal(accountNumber, "200.00"));

        assertWithdrawalOutcomes(responses, 2, 3);
        assertThat(currentBalance(accountId)).isEqualByComparingTo("100.00");
        assertThat(movementCount(accountId)).isEqualTo(2);
        BigDecimal movementTotal = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(amount), 0) FROM account_schema.movement WHERE account_id = ?",
                BigDecimal.class, accountId);
        BigDecimal initialBalance = jdbcTemplate.queryForObject(
                "SELECT initial_balance FROM account_schema.account WHERE id = ?",
                BigDecimal.class, accountId);
        assertThat(movementTotal).isEqualByComparingTo(currentBalance(accountId).subtract(initialBalance));
        assertThat(minimumBalance(accountId)).isGreaterThanOrEqualTo(BigDecimal.ZERO);
    }

    @Test
    void concurrentRequestsWithSameIdempotencyKeyApplyOnlyOneDebit() throws Exception {
        String accountNumber = uniqueAccountNumber();
        Long accountId = createAccount(accountNumber, "1000.00");
        String idempotencyKey = "concurrency-" + UUID.randomUUID();

        List<HttpResult> responses = concurrently(3, () -> request(
                "POST",
                "/movimientos",
                movementBody(accountNumber, "300.00"),
                Map.of("Content-Type", "application/json", "Idempotency-Key", idempotencyKey)));

        assertThat(responses).hasSize(3);
        assertThat(responses).allSatisfy(response ->
                assertThat(response.status()).isEqualTo(HttpStatus.CREATED.value()));
        assertThat(responses).extracting(HttpResult::body).containsOnly(responses.get(0).body());
        assertThat(responses).extracting(HttpResult::location).containsOnly(responses.get(0).location());
        assertThat(currentBalance(accountId)).isEqualByComparingTo("700.00");
        assertThat(movementCount(accountId)).isEqualTo(1);
    }

    private Long createAccount(String initialBalance) throws Exception {
        return createAccount(uniqueAccountNumber(), initialBalance);
    }

    private Long createAccount(String accountNumber, String initialBalance) throws Exception {
        HttpResult response = request(
                "POST",
                "/cuentas",
                """
                {"accountNumber":"%s","accountType":"AHORROS","initialBalance":%s,"customerId":1}
                """.formatted(accountNumber, initialBalance),
                JSON_HEADERS);
        assertThat(response.status()).isEqualTo(HttpStatus.CREATED.value());
        assertThat(response.location()).isNotNull();
        return idFrom(URI.create(response.location()));
    }

    private String uniqueAccountNumber() {
        return "CI-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
    }

    private String accountNumberFor(Long accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT account_number FROM account_schema.account WHERE id = ?",
                String.class, accountId);
    }

    private HttpResult withdrawal(String accountNumber, String amount) throws IOException, InterruptedException {
        return request("POST", "/movimientos", movementBody(accountNumber, amount), JSON_HEADERS);
    }

    private String movementBody(String accountNumber, String amount) {
        return "{\"accountNumber\":\"" + accountNumber + "\",\"amount\":-" + amount + "}";
    }

    private List<HttpResult> concurrently(int threadCount, HttpCall call) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<HttpResult>> futures = new ArrayList<>(threadCount);
        try {
            for (int index = 0; index < threadCount; index++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting for the concurrent request gate");
                    }
                    return call.execute();
                }));
            }
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<HttpResult> results = new ArrayList<>(threadCount);
            for (Future<HttpResult> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertThat(executor.awaitTermination(Duration.ofSeconds(10).toMillis(), TimeUnit.MILLISECONDS))
                    .isTrue();
        }
    }

    private void assertWithdrawalOutcomes(List<HttpResult> responses, int expectedSuccesses, int expectedFailures) {
        assertThat(responses).hasSize(expectedSuccesses + expectedFailures);
        assertThat(responses.stream().filter(response -> response.status() == HttpStatus.CREATED.value()).count())
                .isEqualTo(expectedSuccesses);
        List<HttpResult> failures = responses.stream()
                .filter(response -> response.status() == HttpStatus.UNPROCESSABLE_ENTITY.value())
                .toList();
        assertThat(failures).hasSize(expectedFailures);
        assertThat(failures).allSatisfy(response ->
                assertThat(response.body()).contains("\"detail\":\"Saldo no disponible\""));
        assertThat(responses).allSatisfy(response ->
                assertThat(response.status()).isNotEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value()));
    }

    private BigDecimal currentBalance(Long accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT current_balance FROM account_schema.account WHERE id = ?",
                BigDecimal.class, accountId);
    }

    private BigDecimal minimumBalance(Long accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT LEAST(a.current_balance, COALESCE(MIN(m.balance), a.current_balance)) "
                        + "FROM account_schema.account a LEFT JOIN account_schema.movement m ON m.account_id = a.id "
                        + "WHERE a.id = ? GROUP BY a.current_balance",
                BigDecimal.class, accountId);
    }

    private int movementCount(Long accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM account_schema.movement WHERE account_id = ?",
                Integer.class, accountId);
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

    private Long idFrom(URI location) {
        return Long.valueOf(location.getPath().substring(location.getPath().lastIndexOf('/') + 1));
    }

    @FunctionalInterface
    private interface HttpCall {
        HttpResult execute() throws IOException, InterruptedException;
    }

    private record HttpResult(int status, String location, String body) {
    }
}
