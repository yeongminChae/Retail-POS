package com.toyproject.pos.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestContainer {

    private static final PostgreSQLContainer<?> CONTAINER = new PostgreSQLContainer<>("postgres:17");

    static {
        CONTAINER.start();
    }

    // 여러 컨텍스트가 공유하므로 JVM 종료 시 Ryuk이 정리한다.
    @Bean(destroyMethod = "")
    @ServiceConnection
    PostgreSQLContainer<?> posPostgresContainer() {
        return CONTAINER;
    }
}
