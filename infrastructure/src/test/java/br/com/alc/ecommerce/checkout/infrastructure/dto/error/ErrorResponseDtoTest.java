package br.com.alc.ecommerce.checkout.infrastructure.dto.error;

import br.com.alc.ecommerce.checkout.infrastructure.helper.util.ObjectMapperHelper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SuppressWarnings("java:S5786") // Public required for JUnit test suite
public class ErrorResponseDtoTest {

    @Test
    void whenDeserializingHttpStatusWithCodeAndNameThenShouldReturnHttpStatus() {
        String json = "{\"httpStatus\":\"400 BAD_REQUEST\",\"message\":\"Erro\"}";

        ErrorResponseDto dto = ObjectMapperHelper.getInstance().readValue(json, ErrorResponseDto.class);

        assertEquals(HttpStatus.BAD_REQUEST, dto.getHttpStatus());
        assertEquals("Erro", dto.getMessage());
    }

    @Test
    void whenDeserializingHttpStatusWithNameOnlyThenShouldReturnHttpStatus() {
        String json = "{\"httpStatus\":\"NOT_FOUND\",\"message\":\"Nao encontrado\"}";

        ErrorResponseDto dto = ObjectMapperHelper.getInstance().readValue(json, ErrorResponseDto.class);

        assertEquals(HttpStatus.NOT_FOUND, dto.getHttpStatus());
        assertEquals("Nao encontrado", dto.getMessage());
    }

    @Test
    void whenDeserializingNullHttpStatusThenShouldReturnNull() {
        String json = "{\"httpStatus\":null,\"message\":\"Erro\"}";

        ErrorResponseDto dto = ObjectMapperHelper.getInstance().readValue(json, ErrorResponseDto.class);

        assertNull(dto.getHttpStatus());
        assertEquals("Erro", dto.getMessage());
    }
}
