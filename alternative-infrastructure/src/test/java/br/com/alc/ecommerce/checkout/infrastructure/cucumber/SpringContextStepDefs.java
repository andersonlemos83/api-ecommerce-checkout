package br.com.alc.ecommerce.checkout.infrastructure.cucumber;

import br.com.alc.ecommerce.checkout.infrastructure.EcommerceCheckoutAlternativeInfrastructureApplication;
import br.com.alc.ecommerce.checkout.infrastructure.config.EcommerceCheckoutInfrastructureConfig;
import br.com.alc.ecommerce.checkout.infrastructure.config.KafkaConfig;
import br.com.alc.ecommerce.checkout.infrastructure.config.WireMockConfig;
import br.com.alc.ecommerce.checkout.infrastructure.cucumber.stepdefs.StepDefs;
import br.com.alc.ecommerce.checkout.infrastructure.helper.testcontainers.factory.impl.ContainerFactoryImpl;
import br.com.alc.ecommerce.checkout.infrastructure.helper.util.ObjectMapperHelper;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;
import io.cucumber.java.*;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.web.WebAppConfiguration;

import java.lang.reflect.Type;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@WebAppConfiguration
@ActiveProfiles("test")
@CucumberContextConfiguration
@SuppressWarnings("squid:S2925") // "Thread.sleep" should not be used in tests
@AutoConfigureMockMvc(printOnlyOnFailure = true) // Set false for debug
@SpringBootTest(classes = EcommerceCheckoutAlternativeInfrastructureApplication.class)
@ContextConfiguration(classes = {EcommerceCheckoutAlternativeInfrastructureApplication.class, EcommerceCheckoutInfrastructureConfig.class, KafkaConfig.class, WireMockConfig.class})
public class SpringContextStepDefs extends StepDefs {

    @DynamicPropertySource
    static void containerProperties(DynamicPropertyRegistry registry) {
        var managers = new ContainerFactoryImpl().getInstances();
        var futures = managers.stream()
                .map(c -> CompletableFuture.runAsync(c::start))
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(futures).join();
        managers.forEach(c -> c.registerProperties(registry));
    }

    @DefaultParameterTransformer
    @DefaultDataTableEntryTransformer
    @DefaultDataTableCellTransformer
    public Object defaultTransformer(Object value, Type type) {
        final ObjectMapper objectMapper = ObjectMapperHelper.getInstance();
        final Object handledValue = handleEmptyValues(value);
        final JavaType javaType = objectMapper.constructType(type);
        return objectMapper.convertValue(handledValue, javaType);
    }

    private Object handleEmptyValues(Object value) {
        if (value instanceof Map) {
            Map handledMap = new LinkedHashMap();
            for (Object o : ((Map) value).entrySet()) {
                Map.Entry entry = (Map.Entry) o;
                Object handledValue = handleEmptyValue(entry.getValue());
                entry.setValue(handledValue);
                handledMap.put(entry.getKey(), entry.getValue());
            }
            return handledMap;
        }

        return handleEmptyValue(value);
    }

    private Object handleEmptyValue(Object o) {
        if (o instanceof String && "<empty>".equalsIgnoreCase((String) o)) {
            return "";
        }
        return o;
    }

    @Before
    @Override
    public void initializeContext() {
        super.initializeContext();
    }
}