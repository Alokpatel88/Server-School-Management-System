package com.sms;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Active ONLY under profile 'test' (mvn verify -Pintegration).
 * Under profile 'it-local' (mvn verify -Pit-local), this bean is skipped and local PostgreSQL is used.
 */
@TestConfiguration(proxyBeanMethods = false)
@Profile("test")
public class TestcontainersConfig {

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>("postgres:16-alpine");
    }
}
