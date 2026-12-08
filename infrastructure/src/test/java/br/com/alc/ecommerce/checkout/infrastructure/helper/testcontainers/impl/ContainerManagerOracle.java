package br.com.alc.ecommerce.checkout.infrastructure.helper.testcontainers.impl;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.OracleContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.containers.wait.strategy.WaitAllStrategy;
import org.testcontainers.utility.MountableFile;

import java.time.Duration;

public class ContainerManagerOracle extends AbstractContainerManager {

    private static final int ORACLE_PORT = 1521;

    @Override
    protected GenericContainer createContainer() {
        OracleContainer container = new OracleContainer("gvenzl/oracle-xe:18.4.0-slim-faststart")
                .withPassword("oracle") // SYSTEM
                .withPrivilegedMode(true)
                .withCopyFileToContainer(MountableFile.forClasspathResource("schema.sql"), "/container-entrypoint-initdb.d/init.sql")
                .usingSid()
                .withStartupTimeout(Duration.ofMinutes(3))
                .waitingFor(new WaitAllStrategy()
                        .withStrategy(Wait.forListeningPort())
                        .withStrategy(Wait.forLogMessage(".*DATABASE IS READY TO USE!.*\\n", 1))
                        .withStartupTimeout(Duration.ofMinutes(3)));
        container.withExposedPorts(ORACLE_PORT);
        return container;
    }

    @Override
    protected String createContainerName() {
        return "Oracle";
    }

    @Override
    public void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:oracle:thin:@//" + getInstance().getHost() + ":" + getInstance().getMappedPort(ORACLE_PORT) + "/XEPDB1");
    }
}