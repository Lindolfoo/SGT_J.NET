package br.com.jnet.sgt;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.wait.strategy.Wait;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgres() {
        return new PostgreSQLContainer<>("postgres:17-alpine");
    }

    /** MinIO real para as fotos do checklist. */
    @Bean
    GenericContainer<?> minio() {
        return new GenericContainer<>("bitnamilegacy/minio:2025.7.23")
                .withEnv("MINIO_ROOT_USER", "teste")
                .withEnv("MINIO_ROOT_PASSWORD", "teste-senha-123")
                .withExposedPorts(9000)
                .waitingFor(Wait.forHttp("/minio/health/live").forPort(9000));
    }

    @Bean
    DynamicPropertyRegistrar minioProperties(GenericContainer<?> minio) {
        return registry -> {
            registry.add("app.armazenamento.endpoint", () -> "http://" + minio.getHost() + ":" + minio.getMappedPort(9000));
            registry.add("app.armazenamento.access-key", () -> "teste");
            registry.add("app.armazenamento.secret-key", () -> "teste-senha-123");
        };
    }
}
