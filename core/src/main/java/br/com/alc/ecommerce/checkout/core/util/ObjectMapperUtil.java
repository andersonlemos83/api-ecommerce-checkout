package br.com.alc.ecommerce.checkout.core.util;

import lombok.extern.log4j.Log4j2;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.TimeZone;

import static tools.jackson.databind.DeserializationFeature.*;

@Log4j2
public final class ObjectMapperUtil {

    private static final ObjectMapper objectMapper = JsonMapper.builder()
            .defaultTimeZone(TimeZone.getDefault())
            .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(ACCEPT_FLOAT_AS_INT)
            .disable(FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(FAIL_ON_MISSING_CREATOR_PROPERTIES)
            .enable(ACCEPT_EMPTY_STRING_AS_NULL_OBJECT)
            .enable(SerializationFeature.FAIL_ON_EMPTY_BEANS)
            .build();

    private ObjectMapperUtil() {
    }

    public static ObjectMapper getInstance() {
        return objectMapper;
    }

    public static String generateJson(Object object) {
        try {
            return getInstance().writeValueAsString(object);
        } catch (Exception exception) {
            log.error(exception.getMessage(), exception);
            return object.toString();
        }
    }
}