package br.com.alc.ecommerce.checkout.infrastructure.helper.util;

import br.com.alc.ecommerce.checkout.infrastructure.dto.error.ErrorResponseDto;
import br.com.alc.ecommerce.checkout.infrastructure.dto.sale.SaleResponseDto;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.JsonNodeFactory;

import java.io.InputStream;
import java.util.TimeZone;

import static java.nio.charset.StandardCharsets.UTF_8;
import static tools.jackson.databind.DeserializationFeature.*;

public final class ObjectMapperHelper {

    private static final JsonMapper objectMapper = JsonMapper.builder()
            .defaultTimeZone(TimeZone.getDefault())
            .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(EnumFeature.READ_ENUMS_USING_TO_STRING)
            .disable(ACCEPT_FLOAT_AS_INT)
            .disable(FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .enable(ACCEPT_EMPTY_STRING_AS_NULL_OBJECT)
            .enable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .enable(USE_BIG_DECIMAL_FOR_FLOATS)
            .nodeFactory(new JsonNodeFactory())
            .build();

    private ObjectMapperHelper() {
    }

    public static JsonMapper getInstance() {
        return objectMapper;
    }

    public static String generateJson(Object objeto) {
        try {
            return objectMapper.writeValueAsString(objeto);
        } catch (Exception exception) {
            return "";
        }
    }

    public static JsonNode generateJsonNode(InputStream inputStream) {
        return objectMapper.readValue(inputStream, JsonNode.class);
    }

    public static SaleResponseDto generateSaleResponseDto(ResultActions result) throws Exception {
        return objectMapper.readValue(result.andReturn().getResponse().getContentAsString(UTF_8), SaleResponseDto.class);
    }

    public static ErrorResponseDto generateErrorResponseDto(ResultActions result) throws Exception {
        return objectMapper.readValue(result.andReturn().getResponse().getContentAsString(UTF_8), ErrorResponseDto.class);
    }
}