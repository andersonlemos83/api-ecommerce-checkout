package br.com.alc.ecommerce.checkout.infrastructure.helper.testcontainers.impl;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;

public class ContainerManagerPostgres extends AbstractContainerManager {

    private static final int POSTGRES_PORT = 5432;

    @Override
    protected GenericContainer createContainer() {
        PostgreSQLContainer<?> container = new PostgreSQLContainer<>("postgres:15-alpine")
                .withDatabaseName("ecommerce_db")
                .withUsername("ecommerce_user")
                .withPassword("ecommerce_user")
                .withReuse(false);

        container.withExposedPorts(POSTGRES_PORT);
        return container;
    }

    @Override
    protected String createContainerName() {
        return "PostgreSQL";
    }

    @Override
    public void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> ((PostgreSQLContainer<?>) getInstance()).getJdbcUrl());
    }
}