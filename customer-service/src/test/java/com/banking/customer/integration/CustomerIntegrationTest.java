package com.banking.customer.integration;

import com.banking.customer.application.port.out.CustomerEventPublisherPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CustomerIntegrationTest extends PostgresIntegrationTestBase {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @LocalServerPort
    private int port;

    @MockitoBean
    private CustomerEventPublisherPort customerEventPublisher;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void customerLifecycleUsesDatabaseAndNeverExposesPassword() throws Exception {
        String identification = "IT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        String createBody = """
                {"name":"Integration Customer","gender":"OTHER","age":41,
                 "identification":"%s","address":"1 Test Street","phone":"555-0101","password":"secret-value"}
                """.formatted(identification);

        HttpResult created = request("POST", "/clientes", createBody, Map.of());
        assertThat(created.status()).isEqualTo(HttpStatus.CREATED.value());
        assertThat(created.location()).isNotNull();
        Long customerId = idFrom(URI.create(created.location()));
        assertThat(created.body()).contains("\"name\":\"Integration Customer\"");
        assertThat(created.body()).doesNotContain("secret-value");

        HttpResult retrieved = request("GET", "/clientes/" + customerId, null, Map.of());
        assertThat(retrieved.status()).isEqualTo(HttpStatus.OK.value());
        assertThat(retrieved.body()).contains("\"identification\":\"" + identification + "\"")
                .doesNotContain("secret-value");

        HttpResult page = request("GET", "/clientes?page=0&size=20", null, Map.of());
        assertThat(page.status()).isEqualTo(HttpStatus.OK.value());
        assertThat(page.body()).contains("\"totalElements\"");

        HttpResult updated = request("PUT", "/clientes/" + customerId,
                """
                {"name":"Updated Integration Customer","gender":"OTHER","age":42,
                 "identification":"%s","address":"2 Test Street","phone":"555-0102"}
                """.formatted(identification), Map.of());
        assertThat(updated.status()).isEqualTo(HttpStatus.OK.value());
        assertThat(updated.body()).contains("\"name\":\"Updated Integration Customer\"");

        HttpResult patched = request(
                "PATCH", "/clientes/" + customerId, "{\"address\":\"3 Test Street\"}", Map.of());
        assertThat(patched.status()).isEqualTo(HttpStatus.OK.value());
        assertThat(patched.body()).contains("\"address\":\"3 Test Street\"");

        HttpResult duplicate = request("POST", "/clientes",
                """
                {"name":"Duplicate Customer","gender":"F","age":30,
                 "identification":"%s","address":"Duplicate Street","phone":"555-0199","password":"another-secret"}
                """.formatted(identification), Map.of());
        assertThat(duplicate.status()).isEqualTo(HttpStatus.CONFLICT.value());

        HttpResult deleted = request("DELETE", "/clientes/" + customerId, null, Map.of());
        assertThat(deleted.status()).isEqualTo(HttpStatus.NO_CONTENT.value());
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM customer_schema.customer WHERE id = ?",
                Boolean.class, customerId)).isFalse();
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

    private record HttpResult(int status, String location, String body) {
    }
}
