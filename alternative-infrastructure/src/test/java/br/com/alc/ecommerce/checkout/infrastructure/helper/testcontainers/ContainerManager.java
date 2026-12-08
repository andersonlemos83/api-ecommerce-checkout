package br.com.alc.ecommerce.checkout.infrastructure.helper.testcontainers;

import org.springframework.test.context.DynamicPropertyRegistry;

public interface ContainerManager {

    void start();

    void stop();

    void restart();

    boolean isRunning();

    void registerProperties(DynamicPropertyRegistry registry);

}