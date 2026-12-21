package com.banking.customer.integration;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import java.nio.file.Files;
import java.nio.file.Path;

public abstract class PostgresIntegrationTestBase {

    protected static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
            .withDatabaseName("banking_db")
            .withUsername("banking_user")
            .withPassword("banking_pass")
            .withCopyFileToContainer(
                    MountableFile.forHostPath(findBaseDatos()),
                    "/docker-entrypoint-initdb.d/01-BaseDatos.sql");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void registerDatabaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
                () -> POSTGRES.getJdbcUrl() + "?currentSchema=customer_schema");
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
    }

    private static Path findBaseDatos() {
        Path directory = Path.of("").toAbsolutePath();
        while (directory != null) {
            Path script = directory.resolve("BaseDatos.sql");
            if (Files.isRegularFile(script)) {
                return script;
            }
            directory = directory.getParent();
        }
        throw new IllegalStateException("Unable to locate the repository BaseDatos.sql script");
    }
}
