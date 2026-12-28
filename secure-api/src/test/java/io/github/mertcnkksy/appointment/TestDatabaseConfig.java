package io.github.mertcnkksy.appointment;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
class TestDatabaseConfig {

    @Bean
    PostgreSQLContainer postgres() {
        return new PostgreSQLContainer("postgres:18.7")
                .withDatabaseName("appointments")
                .withUsername("appointments")
                .withPassword("owner-test");
    }

    @Bean
    DynamicPropertyRegistrar databaseProperties(PostgreSQLContainer postgres) {
        return registry -> {
            registry.add("spring.datasource.url", postgres::getJdbcUrl);
            registry.add("DB_PASSWORD", postgres::getPassword);
            registry.add("APP_DB_PASSWORD", () -> "app-test");
            registry.add("JWT_SECRET", () -> "sentetik-test-anahtari-0-0123456789");
        };
    }
}